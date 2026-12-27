package io.github.margantcovka.tvlauncher.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import io.github.margantcovka.tvlauncher.Debug
import io.github.margantcovka.tvlauncher.R
import io.github.margantcovka.tvlauncher.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private val secondary = TextStyle(fontFamily = InterDisplay, fontSize = Tokens.dateSize, color = Tokens.headerSecondary)
private val capsule = RoundedCornerShape(Tokens.capsule)

/** A paisagem fica em um nó independente do título e dos alvos de foco. */
@Composable
internal fun ShelfBackdrop(
    selected: () -> LauncherTile?,
    atTop: () -> Boolean,
    background: Background,
    wallpaper: ImageBitmap?,
    appearance: Appearance,
    shelfHeight: Dp,
) {
    val palette = appearance.theme.palette
    val cinema = appearance.theme == ProjectTheme.CINEMA && background == Background.DYNAMIC
    val aurora = appearance.theme == ProjectTheme.AURORA && background == Background.DYNAMIC
    val fast = appearance.performance == PerformanceProfile.PERFORMANCE
    val resources = LocalContext.current.resources
    val panorama by produceState<ImageBitmap?>(null, cinema) {
        value = if (cinema) withContext(Dispatchers.Default) {
            BitmapFactory.decodeResource(resources, R.drawable.cinema_horizon)?.apply { prepareToDraw() }?.asImageBitmap()
        } else null
    }
    val renderer = remember(palette) { ShelfRenderer(palette.base.toArgb(), palette.light.toArgb(), 0.45f) }
    val rows = appearance.layout == HomeLayout.ROWS
    Spacer(Modifier.fillMaxSize().drawWithCache {
        val gradient = Brush.linearGradient(listOf(palette.base, palette.light, palette.base))
        val shade = Brush.horizontalGradient(listOf(palette.base.copy(alpha = .88f), palette.base.copy(alpha = .36f)))
        val bounds = IntSize(size.width.roundToInt(), size.height.roundToInt())
        val inset = if (rows) Tokens.tileInset else 0.dp
        val width = (size.width - (Tokens.sidePadding + inset).toPx() * 2 -
            (appearance.columns - 1) * Tokens.columnGap.toPx()) / appearance.columns
        val caption = if (appearance.labels == CardLabels.NONE) 6.dp else Tokens.tileCaption
        val height = width * appearance.cardSize.fraction * 9f / 16f
        val trayTop = (shelfHeight + Tokens.sectionHeight + Tokens.rowGap - Tokens.trayPadding).toPx()
        val trayLeft = (Tokens.sidePadding - Tokens.trayPadding).toPx()
        val tray = Size(size.width - trayLeft * 2, height +
            (caption + Tokens.trayPadding + Tokens.gap + if (rows) 12.dp else 0.dp).toPx())
        val corner = CornerRadius(Tokens.trayRadius.toPx())
        val outline = Stroke(1.dp.toPx())
        onDrawBehind {
            val top = atTop()
            val image = when {
                fast && !top && background == Background.DYNAMIC -> null
                background == Background.CUSTOM -> wallpaper
                cinema -> panorama
                aurora && !fast && top -> selected()?.let { renderer.render(it.shelf) }
                else -> null
            }
            if (image != null && !Debug.off(Debug.NO_SHELF)) {
                drawImage(image, dstSize = bounds, filterQuality = FilterQuality.Low)
                if (background == Background.CUSTOM) drawRect(shade)
            } else if (aurora && (top || !fast)) drawRect(gradient) else drawRect(palette.base)
            if (top) {
                val origin = Offset(trayLeft, trayTop)
                drawRoundRect(Tokens.trayColor, origin, tray, corner)
                drawRoundRect(Tokens.hairline, origin, tray, corner, style = outline)
            } else if (image != null || (aurora && !fast)) {
                drawRect(palette.base.copy(alpha = .78f))
            }
        }
    })
}

@Composable
internal fun TopShelf(
    selected: () -> LauncherTile?,
    weather: Weather?,
    appearance: Appearance,
    wifiConnected: Boolean,
    bluetoothState: ConnectivityState?,
    height: Dp,
    settingsFocus: FocusRequester,
    controlsFocus: FocusRequester,
    returnFocus: () -> FocusRequester,
    onSettings: () -> Unit,
    onControl: () -> Unit,
) {
    val clock by rememberClockText()
    val palette = appearance.theme.palette
    val spacing = Arrangement.spacedBy(Tokens.gap)
    Box(Modifier.fillMaxWidth().height(height).padding(top = Tokens.headerTop)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = spacing) {
            Icon(R.drawable.ic_cinema_mark, palette.accent, 37.dp)
            Column {
                BasicText("ProjectOS", style = secondary.copy(fontSize = Tokens.brandSize, fontWeight = FontWeight.Bold, color = Tokens.textPrimary))
                BasicText(stringResource(R.string.project_slogan), style = secondary.copy(fontSize = Tokens.captionSize))
            }
        }
        Column(Modifier.align(Alignment.TopEnd), horizontalAlignment = Alignment.End, verticalArrangement = spacing) {
            if (appearance.clock || appearance.connectivity) {
                Row(
                    Modifier.background(Tokens.statusColor, capsule).border(1.dp, Tokens.hairline, capsule)
                        .padding(horizontal = 15.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = spacing,
                ) {
                    if (appearance.connectivity) {
                        Icon(R.drawable.ic_wifi, if (wifiConnected) Tokens.textPrimary else Tokens.textPrimary.copy(.45f),
                            description = stringResource(if (wifiConnected) R.string.status_wifi_on else R.string.status_wifi_off))
                        bluetoothState?.let {
                            val label = when (it) {
                                ConnectivityState.ON -> R.string.status_bluetooth_on
                                ConnectivityState.OFF -> R.string.status_bluetooth_off
                                ConnectivityState.UNKNOWN -> R.string.status_bluetooth_unknown
                            }
                            Icon(R.drawable.ic_bluetooth, if (it == ConnectivityState.ON) Tokens.textPrimary else Tokens.textPrimary.copy(.48f),
                                description = stringResource(label))
                        }
                    }
                    if (appearance.clock) {
                        BasicText(clock.time, style = secondary.copy(color = Tokens.textPrimary, fontSize = Tokens.clockSize,
                            fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"))
                    }
                }
            }
            if (weather != null) WeatherBadge(weather, palette.accent)
        }
        Column(Modifier.align(Alignment.BottomStart).padding(bottom = Tokens.gap)) {
            val heading = if (appearance.greeting) "${clock.greeting}   ·   ${clock.date}" else clock.date
            BasicText(heading, maxLines = 1, overflow = TextOverflow.Ellipsis, style = secondary.copy(color = palette.accent))
            ShelfTitle(selected)
            Spacer(Modifier.height(14.dp))
            Row(Modifier.focusProperties { down = returnFocus() }, horizontalArrangement = spacing) {
                ShelfAction(R.drawable.ic_settings, stringResource(R.string.tile_settings), settingsFocus, onSettings)
                ShelfAction(R.drawable.ic_controls, "Controle rápido", controlsFocus, onControl)
            }
        }
    }
}

@Composable
private fun ShelfTitle(selected: () -> LauncherTile?) {
    val measurer = rememberTextMeasurer(cacheSize = 16)
    val style = remember {
        TextStyle(color = Tokens.textPrimary, fontSize = Tokens.shelfTitleSize, fontFamily = InterDisplay, fontWeight = FontWeight.Bold)
    }
    // A mudança horizontal invalida só a faixa do título e os dois cartões.
    Spacer(Modifier.fillMaxWidth(.65f).height(62.dp).graphicsLayer().drawWithCache {
        val maxWidth = Constraints(maxWidth = size.width.roundToInt())
        onDrawBehind {
            val tile = selected() ?: return@onDrawBehind
            if (!Debug.off(Debug.NO_TITLE)) {
                val result = measurer.measure(tile.title, style, TextOverflow.Ellipsis, maxLines = 1, constraints = maxWidth)
                drawText(result, topLeft = Offset(0f, (size.height - result.size.height) / 2))
            }
        }
    })
}

@Composable
private fun ShelfAction(icon: Int, title: String, focus: FocusRequester, action: () -> Unit) {
    FocusRow(onClick = action, modifier = Modifier.focusRequester(focus).border(1.dp, Tokens.hairline, RoundedCornerShape(Tokens.rowRadius))) { color ->
        Icon(icon, color)
        Spacer(Modifier.width(8.dp))
        BasicText(title, style = secondary.copy(color = color, fontWeight = FontWeight.SemiBold))
    }
}

@Composable
private fun WeatherBadge(weather: Weather, tint: Color) {
    val icon = when (weather.condition) {
        Condition.CLEAR -> R.drawable.ic_weather_clear
        Condition.NIGHT -> R.drawable.ic_weather_night
        Condition.OVERCAST -> R.drawable.ic_weather_overcast
        Condition.FOG -> R.drawable.ic_weather_fog
        Condition.RAIN -> R.drawable.ic_weather_rain
        Condition.SNOW -> R.drawable.ic_weather_snow
        Condition.STORM -> R.drawable.ic_weather_storm
        Condition.CLOUDY -> R.drawable.ic_weather_cloudy
    }
    Row(Modifier.background(Tokens.statusColor, capsule).padding(horizontal = 14.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, tint)
        BasicText("${weather.temperature}°${if (weather.fahrenheit) "F" else "C"}", style = secondary)
        BasicText(weather.city, Modifier.widthIn(max = 148.dp), style = secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun Icon(id: Int, tint: Color, size: Dp = Tokens.iconSize, description: String? = null) {
    Image(painterResource(id), description, Modifier.size(size), colorFilter = ColorFilter.tint(tint))
}
