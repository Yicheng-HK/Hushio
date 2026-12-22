package org.hushio.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import org.hushio.app.i18n.HushioLanguage
import org.hushio.app.i18n.LocalHushioStrings
import org.hushio.app.state.HushioUiState
import org.hushio.app.theme.isHushioDarkTheme
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.glass.GlassPopupDefaults
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun SettingsScreen(
    state: HushioUiState,
    outerPadding: PaddingValues,
    onColorModeChange: (Int) -> Unit,
    onAccentIndexChange: (Int) -> Unit,
    onLanguageCodeChange: (String) -> Unit,
    onPauseOnHeadsetDisconnectChange: (Boolean) -> Unit,
    onAllowMixWithOtherAppsChange: (Boolean) -> Unit,
    onFadeInOnStartChange: (Boolean) -> Unit,
    onMeanderEnabledChange: (Boolean) -> Unit,
    onProgressiveBlurChange: (Boolean) -> Unit,
    onSquircleChange: (Boolean) -> Unit,
    onAtmosphereBackdropChange: (Boolean) -> Unit,
    onOpenAbout: () -> Unit,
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
    val style = GlassDefaults.style(isDark)
    val popupVisuals = GlassPopupDefaults.visuals(
        style = style,
        material = GlassPopupDefaults.material(),
    )
    val languageLabels = remember(s.followSystem) {
        listOf(s.followSystem) + HushioLanguage.entries.map { it.nativeLabel }
    }
    val selectedLangIndex = remember(state.languageCode) {
        HushioLanguage.StoredOptions.indexOf(state.languageCode).coerceAtLeast(0)
    }

    Scaffold(
        topBar = {
            GlassTopAppBar(
                title = s.tabSettings,
                largeTitle = s.tabSettings,
                isContentScrolled = contentUnderTopBar,
                backdrop = backdrop,
                scrollBehavior = scrollBehavior,
                progressiveBlur = state.enableProgressiveBlur,
                bandBrush = bandBrush,
                bandOverhang = 36.dp,
                style = style,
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
                item(key = "theme-title") {
                    SmallTitle(
                        text = s.sectionTheme,
                        insideMargin = PaddingValues(start = 4.dp, top = 0.dp, bottom = 0.dp),
                    )
                }
                item(key = "theme-card") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        GlassDropdownPreference(
                            title = s.colorMode,
                            items = s.colorModes,
                            selectedIndex = state.colorMode,
                            onSelectedIndexChange = onColorModeChange,
                            backdrop = backdrop,
                            visuals = popupVisuals,
                        )
                        HorizontalDivider(Modifier.fillMaxWidth().padding(horizontal = 16.dp))
                        GlassDropdownPreference(
                            title = s.accentColor,
                            items = s.accents,
                            selectedIndex = state.accentIndex,
                            onSelectedIndexChange = onAccentIndexChange,
                            backdrop = backdrop,
                            visuals = popupVisuals,
                        )
                        HorizontalDivider(Modifier.fillMaxWidth().padding(horizontal = 16.dp))
                        GlassDropdownPreference(
                            title = s.languageLabel,
                            items = languageLabels,
                            selectedIndex = selectedLangIndex,
                            onSelectedIndexChange = { idx ->
                                HushioLanguage.StoredOptions.getOrNull(idx)?.let(onLanguageCodeChange)
                            },
                            backdrop = backdrop,
                            visuals = popupVisuals,
                        )
                    }
                }
                item(key = "playback-title") {
                    SmallTitle(
                        text = s.sectionPlayback,
                        insideMargin = PaddingValues(start = 4.dp, top = 8.dp, bottom = 0.dp),
                    )
                }
                item(key = "playback-card") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        SwitchPreference(
                            title = s.pauseOnHeadsetDisconnect,
                            checked = state.pauseOnHeadsetDisconnect,
                            onCheckedChange = onPauseOnHeadsetDisconnectChange,
                        )
                        HorizontalDivider(Modifier.fillMaxWidth().padding(horizontal = 16.dp))
                        SwitchPreference(
                            title = s.allowMixWithOtherApps,
                            checked = state.allowMixWithOtherApps,
                            onCheckedChange = onAllowMixWithOtherAppsChange,
                        )
                        HorizontalDivider(Modifier.fillMaxWidth().padding(horizontal = 16.dp))
                        SwitchPreference(
                            title = s.fadeInOnStart,
                            checked = state.fadeInOnStart,
                            onCheckedChange = onFadeInOnStartChange,
                        )
                        HorizontalDivider(Modifier.fillMaxWidth().padding(horizontal = 16.dp))
                        SwitchPreference(
                            title = s.meanderLabel,
                            checked = state.meanderEnabled,
                            onCheckedChange = onMeanderEnabledChange,
                        )
                    }
                }
                item(key = "glass-title") {
                    SmallTitle(
                        text = s.sectionGlass,
                        insideMargin = PaddingValues(start = 4.dp, top = 8.dp, bottom = 0.dp),
                    )
                }
                item(key = "glass-card") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        SwitchPreference(
                            title = s.progressiveBlur,
                            checked = state.enableProgressiveBlur,
                            onCheckedChange = onProgressiveBlurChange,
                        )
                        HorizontalDivider(Modifier.fillMaxWidth().padding(horizontal = 16.dp))
                        SwitchPreference(
                            title = s.squircleCorners,
                            checked = state.enableSquircle,
                            onCheckedChange = onSquircleChange,
                        )
                        HorizontalDivider(Modifier.fillMaxWidth().padding(horizontal = 16.dp))
                        SwitchPreference(
                            title = s.atmosphereBackdrop,
                            checked = state.enableAtmosphereBackdrop,
                            onCheckedChange = onAtmosphereBackdropChange,
                        )
                    }
                }
                item(key = "about-title") {
                    SmallTitle(
                        text = s.sectionAbout,
                        insideMargin = PaddingValues(start = 4.dp, top = 8.dp, bottom = 0.dp),
                    )
                }
                item(key = "about-card") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        ArrowPreference(
                            title = s.aboutTitle,
                            summary = "0.1.0-next",
                            onClick = onOpenAbout,
                        )
                    }
                }
            }
        }
    }
}
