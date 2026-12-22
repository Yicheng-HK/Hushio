package org.hushio.app.ui.screens

import android.app.Activity
import android.view.WindowManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.hushio.app.R
import org.hushio.app.i18n.LocalHushioStrings
import org.hushio.app.prefs.HushioPrefs
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun FlipClockPage(
    onBack: () -> Unit,
) {
    val s = LocalHushioStrings.current
    val context = LocalContext.current
    val prefs = remember(context) { HushioPrefs(context) }
    var showSeconds by remember { mutableStateOf(prefs.flipClockShowSeconds) }
    var showControls by remember { mutableStateOf(true) }
    var nowEpochMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    DisposableEffect(context) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val controller = window?.let { androidx.core.view.WindowInsetsControllerCompat(it, it.decorView) }
        val prevLightStatus = controller?.isAppearanceLightStatusBars ?: false
        val prevLightNav = controller?.isAppearanceLightNavigationBars ?: false
        controller?.isAppearanceLightStatusBars = false
        controller?.isAppearanceLightNavigationBars = false
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            controller?.isAppearanceLightStatusBars = prevLightStatus
            controller?.isAppearanceLightNavigationBars = prevLightNav
        }
    }

    LaunchedEffect(showSeconds) {
        while (true) {
            nowEpochMs = System.currentTimeMillis()
            val delayMs = if (showSeconds) 250L else 1_000L
            delay(delayMs)
        }
    }

    val now = remember(nowEpochMs / 1000L) { LocalDateTime.now() }
    val hourText = remember(now.hour) { "%02d".format(now.hour) }
    val minuteText = remember(now.minute) { "%02d".format(now.minute) }
    val secondText = remember(now.second) { "%02d".format(now.second) }
    val dateFormatter = remember(s.datePattern, s.language.locale) {
        DateTimeFormatter.ofPattern(s.datePattern, s.language.locale)
    }
    val dateText = remember(now.toLocalDate()) { now.format(dateFormatter) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { showControls = !showControls },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FlipDigitTile(text = hourText, modifier = Modifier.weight(1f))
                FlipDigitTile(text = minuteText, modifier = Modifier.weight(1f))
            }
            if (showSeconds) {
                Text(
                    text = secondText,
                    style = MiuixTheme.textStyles.title2.copy(
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum",
                        letterSpacing = 2.sp,
                    ),
                    color = Color.White.copy(alpha = 0.55f),
                    modifier = Modifier.padding(top = 18.dp),
                )
            }
            Text(
                text = dateText,
                style = MiuixTheme.textStyles.body2,
                color = Color.White.copy(alpha = 0.45f),
                modifier = Modifier.padding(top = if (showSeconds) 10.dp else 22.dp),
            )
        }

        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .align(Alignment.TopCenter),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_tabler_chevron_left),
                        contentDescription = s.back,
                        modifier = Modifier.size(22.dp),
                        tint = Color.White,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = if (showSeconds) 0.22f else 0.12f))
                        .clickable {
                            val next = !showSeconds
                            showSeconds = next
                            prefs.flipClockShowSeconds = next
                        }
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                ) {
                    Text(
                        text = if (showSeconds) s.hideSeconds else s.showSeconds,
                        style = MiuixTheme.textStyles.footnote1.copy(fontWeight = FontWeight.Medium),
                        color = Color.White,
                    )
                }
            }
        }

    }
}

@Composable
private fun FlipDigitTile(
    text: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(176.dp)
            .squircleSurface(
                color = Color(0xFF171719),
                cornerRadius = 26.dp,
            )
            .squircleBorder(
                width = 0.75.dp,
                color = Color.White.copy(alpha = 0.08f),
                cornerRadius = 26.dp,
            ),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = text,
            transitionSpec = {
                (slideInVertically { -it / 3 } + fadeIn()) togetherWith
                    (slideOutVertically { it / 3 } + fadeOut())
            },
            label = "flipDigit",
        ) { digit ->
            Text(
                text = digit,
                style = MiuixTheme.textStyles.title1.copy(
                    fontSize = 84.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum",
                ),
                color = Color(0xFFF2F2F4),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(Color.Black.copy(alpha = 0.78f)),
        )
    }
}
