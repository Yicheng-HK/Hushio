package org.hushio.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.hushio.app.R
import org.hushio.app.i18n.LocalHushioStrings
import org.hushio.app.state.SoundItem
import org.hushio.app.state.TimerPresets
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.NumberPicker
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.preference.SliderPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

@Composable
fun ActiveSoundsSheet(
    show: Boolean,
    backdrop: Backdrop?,
    progressiveBlur: Boolean,
    activeSounds: List<SoundItem>,
    meanderEnabled: Boolean,
    onMeanderChange: (Boolean) -> Unit,
    onVolumeChange: (id: String, volume: Float) -> Unit,
    onStopSound: (id: String) -> Unit,
    onStopAll: () -> Unit,
    onSaveCombo: (() -> Unit)? = null,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit,
) {
    val s = LocalHushioStrings.current
    val scrollState = rememberScrollState()
    GlassBottomSheet(
        show = show,
        backdrop = backdrop,
        title = null,
        progressiveBlur = progressiveBlur,
        scrollOffset = { scrollState.value.toFloat() },
        insideMargin = DpSize(0.dp, 0.dp),
        onDismissRequest = onDismissRequest,
        onDismissFinished = onDismissFinished,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(innerPadding)
                .padding(top = 12.dp)
                .padding(horizontal = 12.dp)
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (activeSounds.isEmpty()) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    BasicComponent(title = s.noActiveSounds)
                }
            } else {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    activeSounds.forEachIndexed { index, sound ->
                        if (index > 0) {
                            HorizontalDivider(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                            )
                        }
                        SliderPreference(
                            title = sound.title,
                            value = sound.volume,
                            valueText = "${(sound.volume * 100).roundToInt()}%",
                            onValueChange = { onVolumeChange(sound.id, it) },
                            startAction = {
                                Icon(
                                    painter = painterResource(soundIconRes(sound.iconKey)),
                                    contentDescription = null,
                                    modifier = Modifier.padding(end = 12.dp).size(22.dp),
                                    tint = MiuixTheme.colorScheme.primary,
                                )
                            },
                            endActions = {
                                GlassIconButton(
                                    onClick = { onStopSound(sound.id) },
                                    modifier = Modifier.padding(start = 10.dp),
                                    size = 34.dp,
                                    shadow = null,
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_tabler_x),
                                        contentDescription = s.removeContentDesc(sound.title),
                                        modifier = Modifier.size(16.dp),
                                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    )
                                }
                            },
                            insideMargin = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        )
                    }
                }
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    SwitchPreference(
                        title = s.meanderLabel,
                        checked = meanderEnabled,
                        onCheckedChange = onMeanderChange,
                        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    )
                }
                if (activeSounds.size >= 2 && onSaveCombo != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        GlassDialogButton(
                            onClick = {
                                onDismissRequest()
                                onSaveCombo()
                            },
                            modifier = Modifier.weight(1f),
                            role = GlassDialogButtonRole.Primary,
                            minWidth = 0.dp,
                        ) {
                            Text(
                                text = s.saveAsCombo,
                                style = MiuixTheme.textStyles.button,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                        GlassDialogButton(
                            onClick = {
                                onStopAll()
                                onDismissRequest()
                            },
                            modifier = Modifier.weight(1f),
                            role = GlassDialogButtonRole.Destructive,
                            minWidth = 0.dp,
                        ) {
                            Text(
                                text = s.pauseAll,
                                style = MiuixTheme.textStyles.button,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                } else {
                    GlassDialogButton(
                        onClick = {
                            onStopAll()
                            onDismissRequest()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        role = GlassDialogButtonRole.Destructive,
                    ) {
                        Text(text = s.pauseAll, style = MiuixTheme.textStyles.button)
                    }
                }
            }
        }
    }
}

@Composable
fun SleepTimerBottomSheet(
    show: Boolean,
    backdrop: Backdrop?,
    progressiveBlur: Boolean,
    currentMinutes: Int?,
    fadeOut: Boolean,
    onFadeOutChange: (Boolean) -> Unit,
    onSelectMinutes: (Int?) -> Unit,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit,
) {
    val s = LocalHushioStrings.current
    val scrollState = rememberScrollState()
    var pickedHours by remember { mutableIntStateOf(0) }
    var pickedMinutes by remember { mutableIntStateOf(30) }
    LaunchedEffect(show) {
        if (show) {
            val total = currentMinutes ?: 30
            pickedHours = (total / 60).coerceIn(0, 12)
            pickedMinutes = (total % 60).coerceIn(0, 59)
        }
    }
    val totalPicked = pickedHours * 60 + pickedMinutes
    val subtitleText = when {
        totalPicked <= 0 -> s.timerPickValid
        pickedHours == 0 -> s.timerStopInMin(pickedMinutes)
        pickedMinutes == 0 -> s.timerStopInHour(pickedHours)
        else -> s.timerStopInHourMin(pickedHours, pickedMinutes)
    }
    val twoDigit: (Int) -> String = remember { { it.toString().padStart(2, '0') } }

    GlassBottomSheet(
        show = show,
        backdrop = backdrop,
        title = s.sleepTimer,
        progressiveBlur = progressiveBlur,
        scrollOffset = { scrollState.value.toFloat() },
        insideMargin = DpSize(0.dp, 0.dp),
        onDismissRequest = onDismissRequest,
        onDismissFinished = onDismissFinished,
        startAction = {
            GlassIconButton(
                onClick = onDismissRequest,
                modifier = Modifier.padding(start = 12.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_tabler_x),
                    contentDescription = s.cancel,
                    tint = MiuixTheme.colorScheme.onSurface,
                )
            }
        },
        endAction = {
            GlassIconButton(
                onClick = {
                    if (totalPicked > 0) {
                        onSelectMinutes(totalPicked)
                    } else {
                        onSelectMinutes(null)
                    }
                    onDismissRequest()
                },
                modifier = Modifier.padding(end = 12.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_tabler_check),
                    contentDescription = s.confirm,
                    tint = MiuixTheme.colorScheme.onSurface,
                )
            }
        },
        headerBottomContent = {
            Text(
                text = subtitleText,
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(innerPadding)
                .padding(horizontal = 12.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // HyperOS Clock-style dual wheel picker (Hours / Minutes)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    Text(
                        text = s.hourUnit,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = s.minuteUnit,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NumberPicker(
                        value = pickedHours,
                        onValueChange = { pickedHours = it },
                        range = 0..12,
                        label = twoDigit,
                        wrapAround = false,
                        visibleItemCount = 5,
                        modifier = Modifier.weight(1f),
                    )
                    NumberPicker(
                        value = pickedMinutes,
                        onValueChange = { pickedMinutes = it },
                        range = 0..59,
                        label = twoDigit,
                        wrapAround = true,
                        visibleItemCount = 5,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SwitchPreference(
                    title = s.timerFadeOut,
                    checked = fadeOut,
                    onCheckedChange = onFadeOutChange,
                )
            }

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TimerPresets.take(4).forEach { minutes ->
                        val selected = totalPicked == minutes
                        GlassDialogButton(
                            onClick = {
                                pickedHours = minutes / 60
                                pickedMinutes = minutes % 60
                            },
                            modifier = Modifier.weight(1f),
                            role = if (selected) GlassDialogButtonRole.Primary else GlassDialogButtonRole.Normal,
                            minWidth = 0.dp,
                            insideMargin = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = s.minuteShort(minutes),
                                style = MiuixTheme.textStyles.body2,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }

            if (currentMinutes != null) {
                GlassDialogButton(
                    onClick = {
                        onSelectMinutes(null)
                        onDismissRequest()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    role = GlassDialogButtonRole.Destructive,
                ) {
                    Text(text = s.turnOffTimer, style = MiuixTheme.textStyles.button)
                }
            }
        }
    }
}

@Composable
fun AboutHushioDialog(
    show: Boolean,
    backdrop: Backdrop?,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit,
) {
    val s = LocalHushioStrings.current
    GlassDialog(
        show = show,
        backdrop = backdrop,
        title = s.aboutTitle,
        summary = s.aboutBody,
        onDismissRequest = onDismissRequest,
        onDismissFinished = onDismissFinished,
    ) {
        GlassDialogButton(
            onClick = onDismissRequest,
            modifier = Modifier.fillMaxWidth(),
            role = GlassDialogButtonRole.Primary,
        ) {
            Text(text = s.gotIt, style = MiuixTheme.textStyles.button)
        }
    }
}
