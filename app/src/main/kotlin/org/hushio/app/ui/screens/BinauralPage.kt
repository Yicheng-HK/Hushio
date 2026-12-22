package org.hushio.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.hushio.app.R
import org.hushio.app.audio.BinauralPreset
import org.hushio.app.audio.SynthAudioEngine
import org.hushio.app.i18n.LocalHushioStrings
import org.hushio.app.theme.isHushioDarkTheme
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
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
import kotlin.math.roundToInt

@Composable
fun BinauralPage(
    enableProgressiveBlur: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val s = LocalHushioStrings.current
    val isDark = isHushioDarkTheme()
    val colors = MiuixTheme.colorScheme
    val synth = remember(context) { SynthAudioEngine.getInstance(context) }

    val playing by synth.binauralPlaying.collectAsState()
    val preset by synth.binauralPreset.collectAsState()
    val carrierHz by synth.binauralCarrierHz.collectAsState()
    val volume by synth.binauralVolume.collectAsState()

    val surfaceColor = colors.surface
    val backdrop = rememberLayerBackdrop(backgroundColor = surfaceColor)
    val bandBrush = remember(surfaceColor) { GlassTopAppBarDefaults.bandBrush(surfaceColor) }
    val horizontalPadding = GlassTopAppBarDefaults.HorizontalPadding

    val pulse = remember { Animatable(1f) }
    LaunchedEffect(playing, preset) {
        if (!playing) {
            pulse.animateTo(1f, tween(300))
            return@LaunchedEffect
        }
        val periodMs = (1000.0 / preset.beatHz).toInt().coerceIn(500, 2200)
        while (true) {
            pulse.animateTo(1.08f, tween(periodMs / 2, easing = FastOutSlowInEasing))
            pulse.animateTo(0.95f, tween(periodMs / 2, easing = FastOutSlowInEasing))
        }
    }

    Scaffold(
        topBar = {
            GlassTopAppBar(
                title = s.toolBinaural,
                isContentScrolled = false,
                backdrop = backdrop,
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
                        tabs = s.binauralPresets,
                        selectedIndex = preset.index,
                        onSelect = { idx -> synth.setBinauralPreset(BinauralPreset.fromIndex(idx)) },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
                .background(surfaceColor)
                .padding(top = innerPadding.calculateTopPadding())
                .navigationBarsPadding()
                .padding(horizontal = horizontalPadding, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Clean hero frequency ring.
            Box(
                modifier = Modifier.size(220.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(204.dp)
                        .scale(pulse.value)
                        .clip(CircleShape)
                        .alpha(if (playing) 0.16f else 0.08f)
                        .background(colors.primary),
                )
                Box(
                    modifier = Modifier
                        .size(164.dp)
                        .clip(CircleShape)
                        .alpha(if (playing) 0.22f else 0.10f)
                        .background(colors.primary),
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "%.1f Hz".format(preset.beatHz),
                        style = MiuixTheme.textStyles.title1.copy(
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum",
                        ),
                        color = colors.onSurface,
                    )
                    Text(
                        text = s.binauralPresets.getOrElse(preset.index) { preset.name },
                        style = MiuixTheme.textStyles.body2,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    SliderPreference(
                        title = s.binauralCarrierLabel,
                        value = ((carrierHz - 120f) / 240f).coerceIn(0f, 1f),
                        valueText = "${carrierHz.roundToInt()} Hz",
                        onValueChange = { synth.setBinauralCarrierHz(120f + it * 240f) },
                        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    )
                    HorizontalDivider(Modifier.fillMaxWidth().padding(horizontal = 16.dp))
                    SliderPreference(
                        title = s.volumeLabel,
                        value = volume,
                        valueText = "${(volume * 100f).roundToInt()}%",
                        onValueChange = { synth.setBinauralVolume(it) },
                        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    )
                }
                TextButton(
                    text = if (playing) s.pause else s.playLabel,
                    onClick = {
                        if (!playing) onRequestNotificationPermission()
                        synth.toggleBinaural()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = if (playing) {
                        ButtonDefaults.textButtonColors()
                    } else {
                        ButtonDefaults.textButtonColorsPrimary()
                    },
                )
            }
        }
    }
}
