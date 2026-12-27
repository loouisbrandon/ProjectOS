package io.github.margantcovka.tvlauncher.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import io.github.margantcovka.tvlauncher.Debug
import io.github.margantcovka.tvlauncher.R
import io.github.margantcovka.tvlauncher.data.Appearance
import io.github.margantcovka.tvlauncher.data.Background
import io.github.margantcovka.tvlauncher.data.CardLabels
import io.github.margantcovka.tvlauncher.data.Condition
import io.github.margantcovka.tvlauncher.data.ConnectivityState
import io.github.margantcovka.tvlauncher.data.LauncherTile
import io.github.margantcovka.tvlauncher.data.ProjectTheme
import io.github.margantcovka.tvlauncher.data.Weather
import kotlin.math.roundToInt

/** Reads focus in drawing; the grid is not recomposed to paint the hero. */
@Composable
fun TopShelf(
    selected: () -> LauncherTile?,
    visible: () -> Boolean,
    weather: Weather?,
    background: Background,
    wallpaper: ImageBitmap?,
    appearance: Appearance,
    wifiConnected: Boolean,
    bluetoothState: ConnectivityState?,
    shelfHeight: Dp,
    rows: Boolean,
) {
    val palette = appearance.theme.palette
    val renderer = remember(appearance.theme) {
        ShelfRenderer(palette.base.toArgb(), palette.light.toArgb(),
            if (appearance.theme == ProjectTheme.AURORA) 0.25f else 0.42f)
    }
    val gradient = remember(palette) { Brush.horizontalGradient(listOf(palette.light, palette.base, palette.light)) }
    val veil = remember(palette) { Brush.horizontalGradient(listOf(palette.base, palette.base.copy(alpha = 0.54f))) }
    val measurer = rememberTextMeasurer(cacheSize = 32)
    val clock = rememberClockText()
    val slogan = stringResource(R.string.project_slogan)
    val featured = stringResource(R.string.appearance_featured)
    val wifi = painterResource(R.drawable.ic_wifi)
    val bluetooth = painterResource(R.drawable.ic_bluetooth)
    val weatherIcon = weather?.let { painterResource(when (it.condition) {
        Condition.CLEAR -> R.drawable.ic_weather_clear
        Condition.NIGHT -> R.drawable.ic_weather_night
        Condition.OVERCAST -> R.drawable.ic_weather_overcast
        Condition.FOG -> R.drawable.ic_weather_fog
        Condition.RAIN -> R.drawable.ic_weather_rain
        Condition.SNOW -> R.drawable.ic_weather_snow
        Condition.STORM -> R.drawable.ic_weather_storm
        Condition.CLOUDY -> R.drawable.ic_weather_cloudy
    }) }
    val panorama = if (appearance.theme == ProjectTheme.CINEMA && background == Background.DYNAMIC)
        painterResource(R.drawable.cinema_ridge) else null
    val iconTint = remember(palette) { ColorFilter.tint(palette.accent) }
    val heroTitle = TextStyle(color = Tokens.textPrimary, fontSize = 43.sp, fontFamily = InterDisplay, fontWeight = FontWeight.Bold)
    val brand = TextStyle(color = Tokens.textPrimary, fontSize = 21.sp, fontFamily = InterDisplay, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
    val subtitle = TextStyle(color = Tokens.headerSecondary, fontSize = 15.sp, fontFamily = InterDisplay)
    val eyebrow = TextStyle(color = palette.accent, fontSize = 12.sp, fontFamily = InterDisplay, fontWeight = FontWeight.SemiBold, letterSpacing = 2.sp)
    val timeStyle = TextStyle(color = Tokens.textPrimary, fontSize = 28.sp, fontFamily = InterDisplay, fontFeatureSettings = "tnum")
    Spacer(Modifier.fillMaxSize().drawBehind {
        val show = visible()
        val fast = appearance.performance == io.github.margantcovka.tvlauncher.data.PerformanceProfile.PERFORMANCE
        val app = if (show || !fast) selected() else null
        val image = when (background) {
            Background.DYNAMIC -> when (appearance.theme) {
                ProjectTheme.CINEMA, ProjectTheme.MINIMAL -> null
                ProjectTheme.AURORA -> if (fast) null else app?.let { renderer.render(it.shelf) }
            }
            Background.CUSTOM -> wallpaper
            Background.SOLID -> null
        }
        if (image != null && !Debug.off(Debug.NO_SHELF)) {
            drawImage(image, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()), filterQuality = FilterQuality.Low)
            if (background == Background.CUSTOM) drawRect(veil)
        } else if (panorama != null && !Debug.off(Debug.NO_SHELF)) {
            with(panorama) { draw(size) }
            if (!fast) app?.shelf?.firstOrNull()?.let { drawRect(Color(it).copy(alpha = 0.07f)) }
        } else if (background == Background.DYNAMIC && appearance.theme != ProjectTheme.MINIMAL) {
            drawRect(gradient)
        } else {
            drawRect(palette.base)
        }
        if (!show && background != Background.SOLID) drawRect(palette.base.copy(alpha = 0.40f))
        if (!show || Debug.off(Debug.NO_TITLE)) return@drawBehind

        val left = Tokens.sidePadding.toPx()
        val right = size.width - left
        val inset = if (rows) 10.dp.toPx() else 0f
        val cardWidth = (size.width - 2 * (left + inset) - (appearance.columns - 1) * Tokens.columnGap.toPx()) / appearance.columns
        val dockTop = (shelfHeight + Tokens.sectionHeight + Tokens.rowGap - 9.dp).toPx()
        val dockHeight = cardWidth * appearance.cardSize.fraction * 9f / 16f +
            (if (appearance.labels == CardLabels.NONE) 24.dp else 43.dp).toPx() +
            if (rows) 12.dp.toPx() else 0f
        val dockOffset = Offset(left - 15.dp.toPx(), dockTop)
        val dockSize = Size(right - left + 30.dp.toPx(), dockHeight)
        val dockCorner = CornerRadius(23.dp.toPx())
        drawRoundRect(palette.base.copy(alpha = 0.83f), dockOffset, dockSize, dockCorner)
        drawRoundRect(palette.accent.copy(alpha = 0.24f), dockOffset, dockSize, dockCorner,
            style = Stroke(1.dp.toPx()))
        val header = Tokens.headerTop.toPx()
        val text = clock.value
        drawText(measurer.measure("ProjectOS", brand), topLeft = Offset(left, header))
        drawText(measurer.measure(slogan, subtitle), topLeft = Offset(left, header + 28.dp.toPx()))

        var x = right
        if (appearance.clock) {
            val time = measurer.measure(text.time, timeStyle, maxLines = 1)
            x -= time.size.width
            drawText(time, topLeft = Offset(x, header - 2.dp.toPx()))
            x -= 16.dp.toPx()
        }
        if (appearance.connectivity) {
            val icon = 19.dp.toPx()
            bluetoothState?.let { state ->
                x -= icon
                translate(x, header + 4.dp.toPx()) {
                    with(bluetooth) { draw(Size(icon, icon), alpha = if (state == ConnectivityState.ON) 1f else 0.35f, colorFilter = iconTint) }
                }
                x -= 10.dp.toPx()
            }
            translate(x - icon, header + 4.dp.toPx()) {
                with(wifi) { draw(Size(icon, icon), alpha = if (wifiConnected) 1f else 0.35f, colorFilter = iconTint) }
            }
        }
        weather?.let {
            val label = "${it.temperature}°${if (it.fahrenheit) "F" else "C"}"
            val temperature = measurer.measure(label, subtitle, maxLines = 1)
            val city = measurer.measure(it.city, subtitle, TextOverflow.Ellipsis, maxLines = 1,
                constraints = Constraints(maxWidth = (size.width * 0.17f).roundToInt()))
            val icon = 18.dp.toPx()
            val gap = 8.dp.toPx()
            val padding = 10.dp.toPx()
            val width = temperature.size.width + city.size.width + icon + gap * 2 + padding * 2
            val badge = Offset(right - width, header + 35.dp.toPx())
            drawRoundRect(palette.base.copy(alpha = 0.79f), badge, Size(width, 31.dp.toPx()), CornerRadius(10.dp.toPx()))
            translate(badge.x + padding, badge.y + (31.dp.toPx() - icon) / 2) {
                weatherIcon?.let { marker -> with(marker) { draw(Size(icon, icon), colorFilter = iconTint) } }
            }
            val textY = badge.y + (31.dp.toPx() - temperature.size.height) / 2
            val labelX = badge.x + padding + icon + gap
            drawText(temperature, topLeft = Offset(labelX, textY))
            drawText(city, topLeft = Offset(labelX + temperature.size.width + gap, textY))
        }
        val heading = if (appearance.greeting) "${text.greeting}  ·  ${text.date}" else text.date
        drawText(measurer.measure(heading, subtitle, TextOverflow.Ellipsis, maxLines = 1,
            constraints = Constraints(maxWidth = (size.width - 2 * left).roundToInt())),
            topLeft = Offset(left, 84.dp.toPx()))
        drawRoundRect(palette.accent, Offset(left, 117.dp.toPx()), Size(28.dp.toPx(), 2.dp.toPx()), CornerRadius(1.dp.toPx()))
        drawText(measurer.measure(featured, eyebrow), topLeft = Offset(left, 130.dp.toPx()))
        app?.let { tile ->
            val title = measurer.measure(tile.title, heroTitle, TextOverflow.Ellipsis, maxLines = 1,
                constraints = Constraints(maxWidth = (size.width * 0.60f).roundToInt()))
            drawText(title, topLeft = Offset(left, 147.dp.toPx()))
            if (!fast && background == Background.DYNAMIC && appearance.theme == ProjectTheme.AURORA) {
                val width = 174.dp.toPx().roundToInt()
                val height = (width * 9f / 16f).roundToInt()
                drawImage(tile.image, dstOffset = IntOffset((right - width - 12.dp.toPx()).roundToInt(), 77.dp.toPx().roundToInt()),
                    dstSize = IntSize(width, height), filterQuality = FilterQuality.Low)
            }
        }
    })
}
