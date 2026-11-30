package me.marosi.inputs.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import me.marosi.inputs.R
import me.marosi.inputs.data.DailyPhoto
import me.marosi.inputs.model.Appearance
import me.marosi.inputs.model.AutoSelectPolicy
import me.marosi.inputs.model.ClockFormat
import me.marosi.inputs.model.ConnectionState
import me.marosi.inputs.model.Glyph
import me.marosi.inputs.model.HomeBackground
import me.marosi.inputs.model.Palette
import me.marosi.inputs.model.PhotoSource
import me.marosi.inputs.model.ResolvedSource
import me.marosi.inputs.model.isPhoto
import me.marosi.inputs.ui.Countdown
import me.marosi.inputs.ui.LauncherState
import me.marosi.inputs.ui.components.AvatarTile
import me.marosi.inputs.ui.components.FocusPlan
import me.marosi.inputs.ui.components.PillButton
import me.marosi.inputs.ui.components.clockFormatter
import me.marosi.inputs.ui.components.rememberFocusPlan
import me.marosi.inputs.ui.components.rememberFocusedState
import me.marosi.inputs.ui.components.trackFocus
import me.marosi.inputs.ui.icons.SourceAvatar
import me.marosi.inputs.ui.icons.topColor
import me.marosi.inputs.ui.theme.LauncherColors
import kotlinx.coroutines.delay
import java.util.Date
import kotlin.math.ceil

private const val KEY_SETTINGS = "action:settings"
private const val KEY_DEMO = "action:demo"

@Composable
fun HomeScreen(
    state: LauncherState,
    countdown: Countdown?,
    photo: DailyPhoto?,
    homeVisit: Long,
    focusMemory: MutableMap<String, String>,
    onSwitch: (ResolvedSource) -> Unit,
    onOpenSettings: () -> Unit,
    onEnableDemo: () -> Unit,
) {
    val sources = state.home
    val isEmpty = state.loaded && sources.isEmpty()
    val actionKeys = buildList {
        if (isEmpty) add(KEY_DEMO)
        add(KEY_SETTINGS)
    }
    val keys = if (state.loaded) sources.map { it.id } + actionKeys else emptyList()
    val preferred = countdown?.targetId ?: AutoSelectPolicy.initialFocus(sources, state.settings)?.id ?: actionKeys.first()
    val plan = rememberFocusPlan(
        memoryKey = "home",
        memory = focusMemory,
        keys = keys,
        fallback = preferred,
        trigger = homeVisit,
    )

    var focusedId by remember { mutableStateOf<String?>(null) }
    val focusedPalette = sources.firstOrNull { it.id == focusedId }?.appearance?.palette
    val glow by animateColorAsState(
        targetValue = focusedPalette?.topColor?.copy(alpha = 0.16f)
            ?.takeIf { state.settings.background == HomeBackground.INPUT_COLOR }
            ?: Color.Transparent,
        animationSpec = tween(700),
        label = "ambientGlow",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(glow, Color.Transparent),
                        center = Offset(size.width / 2f, size.height * 0.45f),
                        radius = size.width * 0.6f,
                    ),
                )
            },
    ) {
        // The layout already makes room for the caption while the photo is still loading.
        val isPhotoBackground = state.settings.background.isPhoto
        val background = state.settings.background
        if (background.isPattern) PatternBackground(background, Modifier.fillMaxSize())
        if (photo != null) PhotoBackground(photo, blurred = state.settings.blurPhoto)

        if (state.settings.clockFormat != ClockFormat.OFF) {
            Clock(state.settings.clockFormat, Modifier.align(Alignment.TopEnd).padding(top = 32.dp, end = 52.dp))
        }

        Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(24.dp))
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                when {
                    !state.loaded -> Unit
                    isEmpty -> EmptyState(plan = plan, onEnableDemo = onEnableDemo)
                    else -> SourcePicker(
                        sources = sources,
                        countdown = countdown,
                        plan = plan,
                        onFocused = { focusedId = it },
                        onSwitch = onSwitch,
                    )
                }
            }
            if (isPhotoBackground) {
                // The photo's title takes the bottom-left corner, so Settings moves to the right.
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 52.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Box(Modifier.weight(1f)) { if (photo != null) PhotoCaption(photo) }
                    Spacer(Modifier.width(32.dp))
                    SettingsAction(onClick = onOpenSettings, modifier = plan.item(KEY_SETTINGS))
                }
            } else {
                SettingsAction(onClick = onOpenSettings, modifier = plan.item(KEY_SETTINGS))
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SourcePicker(
    sources: List<ResolvedSource>,
    countdown: Countdown?,
    plan: FocusPlan,
    onFocused: (String) -> Unit,
    onSwitch: (ResolvedSource) -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress = remember { Animatable(1f) }
    LaunchedEffect(countdown?.token) {
        if (countdown == null) return@LaunchedEffect
        plan.focus(countdown.targetId)
        progress.snapTo(1f)
        progress.animateTo(0f, tween(countdown.durationMillis.toInt(), easing = LinearEasing))
    }
    val countdownTarget = sources.firstOrNull { it.id == countdown?.targetId }

    val count = sources.size
    val avatarSize = when {
        count <= 4 -> 140.dp
        count <= 6 -> 100.dp
        else -> 88.dp
    }
    val gap = if (count <= 4) 40.dp else 18.dp

    // The countdown sits where a heading would be; the same space is reserved below the row so the
    // avatars stay vertically centred whether or not a countdown is running.
    val countdownAreaHeight = 64.dp
    val countdownGap = 28.dp
    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(modifier = Modifier.height(countdownAreaHeight), contentAlignment = Alignment.BottomCenter) {
            if (countdownTarget != null) {
                val totalSeconds = countdown!!.durationMillis / 1000f
                val secondsLeft = ceil(progress.value * totalSeconds).toInt().coerceAtLeast(1)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.home_countdown, countdownTarget.name, secondsLeft),
                        style = MaterialTheme.typography.headlineSmall,
                        color = LauncherColors.TextPrimary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.home_countdown_cancel),
                        style = MaterialTheme.typography.bodyLarge,
                        color = LauncherColors.TextTertiary,
                    )
                }
            }
        }
        Spacer(Modifier.height(countdownGap))
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .widthIn(min = maxWidth)
                    .padding(horizontal = 48.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally),
            ) {
                sources.forEach { source ->
                    key(source.id) {
                        val isCountdownTarget = countdownTarget?.id == source.id
                        AvatarTile(
                            appearance = source.appearance,
                            name = source.name,
                            avatarSize = avatarSize,
                            sublabel = sublabelFor(source),
                            dimmed = source.isDisconnected,
                            progress = if (isCountdownTarget) progress.value else null,
                            onClick = { onSwitch(source) },
                            modifier = plan.item(source.id).onFocusChanged { if (it.isFocused) onFocused(source.id) },
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(countdownAreaHeight + countdownGap))
    }
}

@Composable
private fun sublabelFor(source: ResolvedSource): String? = when (source.connection) {
    ConnectionState.DISCONNECTED -> stringResource(R.string.status_disconnected)
    ConnectionState.STANDBY -> listOfNotNull(source.portLabel, stringResource(R.string.status_standby)).joinToString(" · ")
    else -> source.portLabel
}

@Composable
private fun EmptyState(plan: FocusPlan, onEnableDemo: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.widthIn(max = 560.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SourceAvatar(appearance = Appearance(Glyph.HDMI, Palette.SILVER), name = "", size = 96.dp)
        Spacer(Modifier.height(28.dp))
        Text(
            text = stringResource(R.string.empty_title),
            style = MaterialTheme.typography.headlineMedium,
            color = LauncherColors.TextPrimary,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.empty_body),
            style = MaterialTheme.typography.bodyLarge,
            color = LauncherColors.TextSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))
        PillButton(
            text = stringResource(R.string.empty_demo),
            onClick = onEnableDemo,
            modifier = plan.item(KEY_DEMO),
        )
    }
}

/**
 * The one small action under the sources. TV settings and the TV's own home screen are reached from
 * Settings (and the latter also by long-pressing Home), so they don't compete with the sources here.
 */
@Composable
private fun SettingsAction(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interactionSource = remember { MutableInteractionSource() }
    val focusedState = rememberFocusedState(interactionSource)
    val focused = focusedState.value
    Surface(
        onClick = onClick,
        modifier = modifier.trackFocus(focusedState),
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(CircleShape),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.08f),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (focused) LauncherColors.RowFocused else Color.White.copy(alpha = 0.08f),
            contentColor = if (focused) LauncherColors.RowFocusedText else LauncherColors.TextTertiary,
            focusedContainerColor = LauncherColors.RowFocused,
            focusedContentColor = LauncherColors.RowFocusedText,
            pressedContainerColor = LauncherColors.RowFocused,
            pressedContentColor = LauncherColors.RowFocusedText,
        ),
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 18.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(
                text = stringResource(R.string.action_settings),
                style = MaterialTheme.typography.labelLarge,
                color = if (focused) LauncherColors.RowFocusedText else LauncherColors.TextSecondary,
            )
        }
    }
}

@Composable
private fun PhotoBackground(photo: DailyPhoto, blurred: Boolean) {
    Image(
        bitmap = photo.image,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        // Blur needs Android 12; older TVs show the photo sharp, with the same shade on top.
        modifier = Modifier
            .fillMaxSize()
            .then(if (blurred) Modifier.blur(PHOTO_BLUR, BlurredEdgeTreatment.Rectangle) else Modifier),
    )
    // Darker at the top (clock), lighter in the middle, darkest at the bottom (title and Settings).
    // Bright photos (snow, sky) still need enough shade for the white labels under the inputs.
    Box(
        modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(
                0f to Color.Black.copy(alpha = 0.55f),
                0.3f to Color.Black.copy(alpha = 0.4f),
                0.65f to Color.Black.copy(alpha = 0.5f),
                1f to Color.Black.copy(alpha = 0.85f),
            ),
        ),
    )
}

private val PHOTO_BLUR = 6.dp

@Composable
private fun PhotoCaption(photo: DailyPhoto) {
    Column {
        Text(
            text = photo.title,
            style = MaterialTheme.typography.titleMedium,
            color = LauncherColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = photoCreditLine(photo.credit, photoSourceName(photo.source)),
            style = MaterialTheme.typography.bodySmall,
            color = LauncherColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** "© Who · Source", without repeating the source when the credit is only its name ("NASA"). */
internal fun photoCreditLine(credit: String, sourceName: String): String =
    if (credit.isBlank() || sourceName.contains(credit, ignoreCase = true)) sourceName else "$credit · $sourceName"

@Composable
internal fun photoSourceName(source: PhotoSource): String = stringResource(
    when (source) {
        PhotoSource.BING -> R.string.photo_source_bing
        PhotoSource.WIKIMEDIA -> R.string.photo_source_wikimedia
        PhotoSource.NASA -> R.string.photo_source_nasa
        PhotoSource.EARTH_VIEW -> R.string.photo_source_earth_view
    },
)

@Composable
private fun Clock(clockFormat: ClockFormat, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val format = remember(context, clockFormat) { clockFormatter(context, clockFormat) }
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(60_000L - System.currentTimeMillis() % 60_000L)
        }
    }
    Text(
        text = format.format(now),
        modifier = modifier,
        fontSize = 26.sp,
        fontWeight = FontWeight.Light,
        color = LauncherColors.TextSecondary,
    )
}
