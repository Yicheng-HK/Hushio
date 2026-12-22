package org.hushio.app.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import org.hushio.app.R
import org.hushio.app.audio.NoiseColorMode
import org.hushio.app.audio.SynthAudioEngine
import org.hushio.app.i18n.LocalHushioStrings
import org.hushio.app.theme.isHushioDarkTheme
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.preference.SliderPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import kotlin.math.roundToInt

@Composable
fun NoiseSynthPage(
    enableProgressiveBlur: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val s = LocalHushioStrings.current
    val isDark = isHushioDarkTheme()
    val colors = MiuixTheme.colorScheme
    val synth = remember(context) { SynthAudioEngine.getInstance(context) }

    val playing by synth.noisePlaying.collectAsState()
    val mode by synth.noiseMode.collectAsState()
    val volume by synth.noiseVolume.collectAsState()
    val eqBands by synth.noiseEqBands.collectAsState()

    val scrollBehavior = MiuixScrollBehavior()
    val listState = rememberLazyListState()
    val contentUnderTopBar by remember(listState, scrollBehavior) {
        computedStateOf { listState.canScrollBackward || scrollBehavior.state.overscrollOffset < -1f }
    }
    val surfaceColor = colors.surface
    val backdrop = rememberLayerBackdrop(backgroundColor = surfaceColor)
    val bandBrush = remember(surfaceColor) { GlassTopAppBarDefaults.bandBrush(surfaceColor) }
    val horizontalPadding = GlassTopAppBarDefaults.HorizontalPadding

    Scaffold(
        topBar = {
            GlassTopAppBar(
                title = s.toolNoiseSynth,
                largeTitle = s.toolNoiseSynth,
                isContentScrolled = contentUnderTopBar,
                backdrop = backdrop,
                scrollBehavior = scrollBehavior,
                progressiveBlur = enableProgressiveBlur,
                bandBrush = bandBrush,
                style = GlassDefaults.style(isDark),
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
                bottomContent = {
                    GlassSegmentedTabRow(
                        tabs = s.noiseModes,
                        selectedIndex = mode.index,
                        onSelect = { idx -> synth.setNoiseMode(NoiseColorMode.fromIndex(idx)) },
                        backdrop = backdrop,
                        surfaceAlpha = 0f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalPadding)
                            .padding(top = 6.dp, bottom = 10.dp),
                    )
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
                .background(surfaceColor),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .scrollEndHaptic()
                    .overScrollVertical(onOffsetChanged = { scrollBehavior.state.overscrollOffset = it })
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .navigationBarsPadding(),
                overscrollEffect = null,
                contentPadding = PaddingValues(
                    start = horizontalPadding,
                    end = horizontalPadding,
                    top = innerPadding.calculateTopPadding() + 10.dp,
                    bottom = innerPadding.calculateBottomPadding() + 28.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "playback-card") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        SliderPreference(
                            title = s.volumeLabel,
                            value = volume,
                            valueText = "${(volume * 100f).roundToInt()}%",
                            onValueChange = { synth.setNoiseVolume(it) },
                            insideMargin = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        )
                    }
                }
                item(key = "action-row") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        TextButton(
                            text = if (playing) s.pause else s.playLabel,
                            onClick = {
                                if (!playing) onRequestNotificationPermission()
                                synth.toggleNoise()
                            },
                            modifier = Modifier.weight(1f),
                            colors = if (playing) {
                                ButtonDefaults.textButtonColors()
                            } else {
                                ButtonDefaults.textButtonColorsPrimary()
                            },
                        )
                        TextButton(
                            text = s.reset,
                            onClick = { synth.resetNoiseEq() },
                            modifier = Modifier.weight(0.55f),
                        )
                    }
                }
                item(key = "eq-title") {
                    SmallTitle(
                        text = s.eqSectionTitle,
                        insideMargin = PaddingValues(start = 4.dp, top = 8.dp, bottom = 0.dp),
                    )
                }
                item(key = "eq-card") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SynthAudioEngine.EQ_LABELS.forEachIndexed { idx, label ->
                                if (idx > 0) {
                                    HorizontalDivider(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp),
                                    )
                                }
                                val bandVal = eqBands.getOrElse(idx) { 0.5f }
                                val db = ((bandVal - 0.5f) * 24f).roundToInt()
                                val dbText = when {
                                    db > 0 -> "+$db dB"
                                    else -> "$db dB"
                                }
                                SliderPreference(
                                    title = label,
                                    value = bandVal,
                                    valueText = dbText,
                                    onValueChange = { synth.setNoiseEqBand(idx, it) },
                                    insideMargin = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                )
                            }
                        }
                    }
                }
                item(key = "tail") {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}
