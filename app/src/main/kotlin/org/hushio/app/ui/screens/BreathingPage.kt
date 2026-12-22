package org.hushio.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.hushio.app.R
import org.hushio.app.i18n.LocalHushioStrings
import org.hushio.app.theme.isHushioDarkTheme
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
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
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class BreathPreset(
    val shortLabel: String,
    val title: String,
    val subtitle: String,
    val inhaleSec: Int,
    val holdSec: Int,
    val exhaleSec: Int,
    val holdAfterSec: Int,
)

private val BreathPresets = listOf(
    BreathPreset("4-7-8", "4-7-8 助眠呼吸", "吸 4 · 屏 7 · 呼 8", 4, 7, 8, 0),
    BreathPreset("箱式", "箱式呼吸", "吸 4 · 屏 4 · 呼 4 · 停 4", 4, 4, 4, 4),
    BreathPreset("腹式", "放松腹式呼吸", "吸 4 · 呼 6", 4, 0, 6, 0),
    BreathPreset("减压", "4-2-6 减压呼吸", "吸 4 · 屏 2 · 呼 6", 4, 2, 6, 0),
)

private enum class BreathPhase(val label: String) {
    Inhale("吸气"),
    Hold("屏息"),
    Exhale("呼气"),
    HoldAfter("停顿"),
}

private const val PETAL_COUNT = 8

@Composable
fun BreathingPage(
    enableProgressiveBlur: Boolean,
    onBack: () -> Unit,
) {
    val s = LocalHushioStrings.current
    val isDark = isHushioDarkTheme()
    val colors = MiuixTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val surfaceColor = colors.surface
    val backdrop = rememberLayerBackdrop(backgroundColor = surfaceColor)
    val bandBrush = remember(surfaceColor) { GlassTopAppBarDefaults.bandBrush(surfaceColor) }
    val presetLabels = s.breathPresetLabels

    var methodIndex by remember { mutableIntStateOf(0) }
    val preset = BreathPresets[methodIndex]
    var running by remember { mutableStateOf(false) }
    var phase by remember { mutableStateOf(BreathPhase.Inhale) }
    var phaseSecondsLeft by remember { mutableIntStateOf(preset.inhaleSec) }
    var rounds by remember { mutableIntStateOf(0) }

    fun durationOf(target: BreathPhase): Int = when (target) {
        BreathPhase.Inhale -> preset.inhaleSec
        BreathPhase.Hold -> preset.holdSec
        BreathPhase.Exhale -> preset.exhaleSec
        BreathPhase.HoldAfter -> preset.holdAfterSec
    }

    fun nextPhase(current: BreathPhase): BreathPhase {
        val sequence = buildList {
            if (preset.inhaleSec > 0) add(BreathPhase.Inhale)
            if (preset.holdSec > 0) add(BreathPhase.Hold)
            if (preset.exhaleSec > 0) add(BreathPhase.Exhale)
            if (preset.holdAfterSec > 0) add(BreathPhase.HoldAfter)
        }
        val idx = sequence.indexOf(current).coerceAtLeast(0)
        return sequence[(idx + 1) % sequence.size]
    }

    LaunchedEffect(methodIndex) {
        running = false
        phase = BreathPhase.Inhale
        phaseSecondsLeft = preset.inhaleSec
        rounds = 0
    }

    LaunchedEffect(running, methodIndex) {
        if (!running) return@LaunchedEffect
        while (running) {
            if (phaseSecondsLeft > 1) {
                delay(1_000L)
                phaseSecondsLeft -= 1
            } else {
                delay(1_000L)
                val next = nextPhase(phase)
                if (next == BreathPhase.Inhale) rounds += 1
                phase = next
                phaseSecondsLeft = durationOf(next)
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }

    // Continuous Animatables prevent any angle or scale snap across idle, start, pause, and reset.
    val bloomAnim = remember { Animatable(0.68f) }
    val rotationAnim = remember { Animatable(0f) }

    LaunchedEffect(running) {
        if (running) return@LaunchedEffect
        // Idle ambient pulse + slow meditative spin starting from the exact current pose.
        launch {
            while (true) {
                bloomAnim.animateTo(
                    targetValue = 0.78f,
                    animationSpec = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
                )
                bloomAnim.animateTo(
                    targetValue = 0.62f,
                    animationSpec = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
                )
            }
        }
        while (true) {
            rotationAnim.snapTo(rotationAnim.value % 360f)
            rotationAnim.animateTo(
                targetValue = rotationAnim.value + 360f,
                animationSpec = tween(durationMillis = 42_000, easing = LinearEasing),
            )
        }
    }

    LaunchedEffect(running, phase, methodIndex) {
        if (!running) return@LaunchedEffect
        val durationMs = durationOf(phase).coerceAtLeast(1) * 1000
        val (targetBloom, deltaDeg) = when (phase) {
            BreathPhase.Inhale -> 1.0f to 54f
            BreathPhase.Hold -> 0.96f to 14f
            BreathPhase.Exhale -> 0.16f to -54f
            BreathPhase.HoldAfter -> 0.16f to -10f
        }
        val rotEasing = if (phase == BreathPhase.Hold || phase == BreathPhase.HoldAfter) {
            LinearEasing
        } else {
            FastOutSlowInEasing
        }
        launch {
            bloomAnim.animateTo(
                targetValue = targetBloom,
                animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
            )
        }
        rotationAnim.animateTo(
            targetValue = rotationAnim.value + deltaDeg,
            animationSpec = tween(durationMillis = durationMs, easing = rotEasing),
        )
    }

    val bloom = bloomAnim.value
    val rotationDeg = rotationAnim.value

    Scaffold(
        topBar = {
            GlassTopAppBar(
                title = s.toolBreathing,
                expandable = false,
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
                        tabs = presetLabels,
                        selectedIndex = methodIndex,
                        onSelect = { methodIndex = it },
                        backdrop = backdrop,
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
                .layerBackdrop(backdrop)
                .background(surfaceColor)
                .padding(top = innerPadding.calculateTopPadding())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = s.breathPresetTitles.getOrElse(methodIndex) { preset.title },
                    style = MiuixTheme.textStyles.title3.copy(fontWeight = FontWeight.Medium),
                    color = colors.onSurface,
                )
                Text(
                    text = s.breathPresetSubtitles.getOrElse(methodIndex) { preset.subtitle },
                    style = MiuixTheme.textStyles.footnote1,
                    color = colors.onSurfaceVariantSummary,
                )
            }

            // Unobstructed Apple-Mindfulness-inspired layered petal rosette with caption cleanly below.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                BreathRosette(
                    bloom = bloom,
                    rotationDeg = rotationDeg,
                    isDark = isDark,
                    accentColor = colors.primary,
                    modifier = Modifier.size(276.dp),
                )
                if (running) {
                    Spacer(modifier = Modifier.height(22.dp))
                    val phaseLabel = when (phase) {
                        BreathPhase.Inhale -> s.breathInhale
                        BreathPhase.Hold -> s.breathHold
                        BreathPhase.Exhale -> s.breathExhale
                        BreathPhase.HoldAfter -> s.breathPause
                    }
                    Text(
                        text = "$phaseLabel · $phaseSecondsLeft",
                        style = MiuixTheme.textStyles.title2.copy(
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum",
                        ),
                        color = colors.onSurface,
                        textAlign = TextAlign.Center,
                    )
                }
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
                            text = s.completedRounds,
                            style = MiuixTheme.textStyles.body2,
                            color = colors.onSurfaceVariantSummary,
                        )
                        Text(
                            text = s.roundsCount(rounds),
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
                            phase = BreathPhase.Inhale
                            phaseSecondsLeft = preset.inhaleSec
                            rounds = 0
                        },
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        text = if (running) s.pause else s.start,
                        onClick = {
                            if (!running) {
                                phase = BreathPhase.Inhale
                                phaseSecondsLeft = preset.inhaleSec
                            }
                            running = !running
                        },
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                        modifier = Modifier.weight(1.6f),
                    )
                }
            }
        }
    }
}

@Composable
private fun BreathRosette(
    bloom: Float,
    rotationDeg: Float,
    isDark: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    // Dark mode: additive luminous Screen glow. Light mode: optical watercolor-glass Multiply
    // petals with meniscus rim definition + crisp frosted specular highlights so intersections
    // deepen cleanly into jewel teal/sapphire instead of looking washed out on pale surfaces.
    val tealTone = remember(isDark) {
        if (isDark) Color(0xFF56E0C8) else Color(0xFF14C2B0)
    }
    val cyanTone = remember(isDark, accentColor) {
        lerp(if (isDark) Color(0xFF3CC2F2) else Color(0xFF1C8AF5), accentColor, if (isDark) 0.35f else 0.30f)
    }
    val petalAlpha = if (isDark) 0.36f + 0.14f * bloom else 0.24f + 0.08f * bloom

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val canvasRadius = size.minDimension / 2f

        // Soft ambient halo beneath the rosette.
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    cyanTone.copy(alpha = (if (isDark) 0.22f else 0.11f) * (0.65f + 0.35f * bloom)),
                    tealTone.copy(alpha = (if (isDark) 0.08f else 0.055f) * (0.65f + 0.35f * bloom)),
                    Color.Transparent,
                ),
                center = center,
                radius = canvasRadius * 1.08f,
            ),
            radius = canvasRadius * 1.08f,
            center = center,
        )

        val basePetalRadius = canvasRadius * 0.50f
        val petalRadius = basePetalRadius * (0.64f + 0.36f * bloom)
        val spreadDistance = canvasRadius * 0.45f * bloom
        val baseRad = rotationDeg * (PI / 180.0)

        if (isDark) {
            for (i in 0 until PETAL_COUNT) {
                val angle = baseRad + (2.0 * PI * i / PETAL_COUNT)
                val cx = center.x + (cos(angle) * spreadDistance).toFloat()
                val cy = center.y + (sin(angle) * spreadDistance).toFloat()
                val t = if (i % 2 == 0) 0f else 1f
                val color = lerp(tealTone, cyanTone, t)
                val innerHighlight = lerp(color, Color.White, 0.28f)

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            innerHighlight.copy(alpha = petalAlpha * 0.92f),
                            color.copy(alpha = petalAlpha * 0.65f),
                            color.copy(alpha = petalAlpha * 0.12f),
                        ),
                        center = Offset(cx, cy),
                        radius = petalRadius,
                    ),
                    radius = petalRadius,
                    center = Offset(cx, cy),
                    blendMode = BlendMode.Screen,
                )
            }

            // Delicate luminous center core when petals fold inward on exhale.
            val coreAlpha = (1f - bloom * 0.65f).coerceIn(0.15f, 0.7f) * 0.55f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = coreAlpha),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = canvasRadius * (0.28f + 0.10f * (1f - bloom)),
                ),
                radius = canvasRadius * (0.28f + 0.10f * (1f - bloom)),
                center = center,
                blendMode = BlendMode.Screen,
            )
        } else {
            // Soft silk-watercolor Multiply petals matching dark mode's exact floral clarity:
            // no hard wireframe strokes, no overly wide fog — gentle color body out to ~0.88,
            // melting smoothly over the outer ~12% in mint-aqua -> sky -> soft periwinkle.
            val mintAqua = Color(0xFF33CFC2)
            val sereneSky = lerp(Color(0xFF4CA4F5), accentColor, 0.22f)
            val softIris = Color(0xFF6B8BF2)
            val softAlpha = 0.19f + 0.07f * bloom

            for (i in 0 until PETAL_COUNT) {
                val angle = baseRad + (2.0 * PI * i / PETAL_COUNT)
                val pc = Offset(
                    x = center.x + (cos(angle) * spreadDistance).toFloat(),
                    y = center.y + (sin(angle) * spreadDistance).toFloat(),
                )
                val phaseT = 0.5f + 0.5f * sin(2.0 * PI * i / PETAL_COUNT).toFloat()
                val color = if (phaseT < 0.5f) {
                    lerp(mintAqua, sereneSky, phaseT * 2f)
                } else {
                    lerp(sereneSky, softIris, (phaseT - 0.5f) * 2f)
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.00f to color.copy(alpha = softAlpha * 0.64f),
                            0.62f to color.copy(alpha = softAlpha * 0.78f),
                            0.88f to color.copy(alpha = softAlpha * 0.90f),
                            0.95f to color.copy(alpha = softAlpha * 0.36f),
                            1.00f to color.copy(alpha = 0f),
                        ),
                        center = pc,
                        radius = petalRadius,
                    ),
                    radius = petalRadius,
                    center = pc,
                    blendMode = BlendMode.Multiply,
                )
            }

            // Gentle misty pearl core so contracted exhale feels velvety instead of dense.
            val coreRadius = canvasRadius * (0.40f + 0.08f * (1f - bloom))
            val coreAlpha = (0.34f - 0.08f * bloom).coerceIn(0.22f, 0.38f)
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.00f to Color.White.copy(alpha = coreAlpha),
                        0.45f to Color.White.copy(alpha = coreAlpha * 0.42f),
                        1.00f to Color.Transparent,
                    ),
                    center = center,
                    radius = coreRadius,
                ),
                radius = coreRadius,
                center = center,
            )
        }
    }
}
