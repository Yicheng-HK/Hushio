package org.hushio.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import org.hushio.app.i18n.LocalHushioStrings
import org.hushio.app.state.ExploreDestination
import org.hushio.app.state.HushioUiState
import org.hushio.app.theme.isHushioDarkTheme
import org.hushio.app.ui.components.hushioUiIconRes
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun ExploreScreen(
    state: HushioUiState,
    outerPadding: PaddingValues,
    onOpenDestination: (ExploreDestination) -> Unit,
    onWeatherEnabledChange: (Boolean) -> Unit,
) {
    val s = LocalHushioStrings.current
    val isDark = isHushioDarkTheme()
    val scrollBehavior = MiuixScrollBehavior()
    val listState = rememberLazyListState()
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

    Scaffold(
        topBar = {
            GlassTopAppBar(
                title = s.tabExplore,
                largeTitle = s.tabExplore,
                isContentScrolled = contentUnderTopBar,
                backdrop = backdrop,
                scrollBehavior = scrollBehavior,
                progressiveBlur = state.enableProgressiveBlur,
                bandBrush = bandBrush,
                bandOverhang = 36.dp,
                style = GlassDefaults.style(isDark),
            )
        },
    ) { innerPadding ->
        val contentPadding = PaddingValues(
            start = horizontalPadding,
            end = horizontalPadding,
            top = innerPadding.calculateTopPadding() + 8.dp,
            bottom = maxOf(innerPadding.calculateBottomPadding(), outerPadding.calculateBottomPadding()) + 24.dp,
        )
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
                    .overScrollVertical(onOffsetChanged = onOverscrollChanged)
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                overscrollEffect = null,
                contentPadding = contentPadding,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "tools-title") {
                    SmallTitle(
                        text = s.sectionTools,
                        insideMargin = PaddingValues(start = 4.dp, top = 0.dp, bottom = 0.dp),
                    )
                }
                item(key = "tools-card") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        ArrowPreference(
                            title = s.toolBreathing,
                            startAction = {
                                Icon(
                                    painter = painterResource(hushioUiIconRes("wave")),
                                    contentDescription = null,
                                    modifier = Modifier.padding(end = 12.dp).size(22.dp),
                                    tint = MiuixTheme.colorScheme.primary,
                                )
                            },
                            onClick = { onOpenDestination(ExploreDestination.Breathing) },
                        )
                        HorizontalDivider(Modifier.fillMaxWidth().padding(horizontal = 16.dp))
                        ArrowPreference(
                            title = s.toolTomato,
                            startAction = {
                                Icon(
                                    painter = painterResource(hushioUiIconRes("timer")),
                                    contentDescription = null,
                                    modifier = Modifier.padding(end = 12.dp).size(22.dp),
                                    tint = MiuixTheme.colorScheme.primary,
                                )
                            },
                            onClick = { onOpenDestination(ExploreDestination.FocusTimer) },
                        )
                        HorizontalDivider(Modifier.fillMaxWidth().padding(horizontal = 16.dp))
                        ArrowPreference(
                            title = s.toolFlipClock,
                            startAction = {
                                Icon(
                                    painter = painterResource(hushioUiIconRes("night")),
                                    contentDescription = null,
                                    modifier = Modifier.padding(end = 12.dp).size(22.dp),
                                    tint = MiuixTheme.colorScheme.primary,
                                )
                            },
                            onClick = { onOpenDestination(ExploreDestination.FlipClock) },
                        )
                        HorizontalDivider(Modifier.fillMaxWidth().padding(horizontal = 16.dp))
                        ArrowPreference(
                            title = s.toolNoiseSynth,
                            startAction = {
                                Icon(
                                    painter = painterResource(hushioUiIconRes("audio")),
                                    contentDescription = null,
                                    modifier = Modifier.padding(end = 12.dp).size(22.dp),
                                    tint = MiuixTheme.colorScheme.primary,
                                )
                            },
                            onClick = { onOpenDestination(ExploreDestination.NoiseSynth) },
                        )
                        HorizontalDivider(Modifier.fillMaxWidth().padding(horizontal = 16.dp))
                        ArrowPreference(
                            title = s.toolBinaural,
                            startAction = {
                                Icon(
                                    painter = painterResource(hushioUiIconRes("focus")),
                                    contentDescription = null,
                                    modifier = Modifier.padding(end = 12.dp).size(22.dp),
                                    tint = MiuixTheme.colorScheme.primary,
                                )
                            },
                            onClick = { onOpenDestination(ExploreDestination.Binaural) },
                        )
                    }
                }
                item(key = "weather-card") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        SwitchPreference(
                            title = s.weatherEnableTitle,
                            checked = state.weatherEnabled,
                            onCheckedChange = onWeatherEnabledChange,
                            startAction = {
                                Icon(
                                    painter = painterResource(hushioUiIconRes("cloud")),
                                    contentDescription = null,
                                    modifier = Modifier.padding(end = 12.dp).size(22.dp),
                                    tint = if (state.weatherEnabled) {
                                        MiuixTheme.colorScheme.primary
                                    } else {
                                        MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    },
                                )
                            },
                        )
                    }
                }
                item(key = "note") {
                    Spacer(modifier = Modifier.padding(bottom = 8.dp))
                }
            }
        }
    }
}
