package io.github.margantcovka.tvlauncher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.margantcovka.tvlauncher.R
import io.github.margantcovka.tvlauncher.data.Catalog
import io.github.margantcovka.tvlauncher.data.LauncherTile
import io.github.margantcovka.tvlauncher.data.Section

internal object PanelTokens {
    val safeVertical = 28.dp
    val inset = 16.dp
    val gutter = 42.dp
    val listGap = 6.dp
    val divider = 1.dp
    val categoryIcon = 19.dp
    val symbolBox = 92.dp
    val symbol = 46.dp
    val preview = DpSize(56.dp, 31.5.dp)
    val valueLimit = 270.dp
    const val dim = 0.68f
    val heading = TextStyle(fontFamily = InterDisplay, fontWeight = FontWeight.Bold,
        fontSize = Tokens.panelTitleSize, color = Tokens.textPrimary)
    val item = TextStyle(fontFamily = InterDisplay, fontWeight = FontWeight.SemiBold,
        fontSize = Tokens.bodySize, color = Tokens.textPrimary)
    val detail = TextStyle(fontFamily = InterDisplay, fontWeight = FontWeight.Medium,
        fontSize = 15.sp, lineHeight = 20.sp, color = Tokens.textSecondary)
    val caption = detail.copy(fontSize = Tokens.captionSize, lineHeight = 16.sp)
}

/** Margens de projeção e áreas de foco comuns aos painéis de tela cheia. */
@Composable
internal fun SettingsFrame(
    sidebar: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalProjectPalette.current
    val backdrop = remember(palette) {
        Brush.linearGradient(listOf(Tokens.panel, Tokens.background, palette.base))
    }
    Row(
        Modifier.fillMaxSize().background(backdrop)
            .padding(horizontal = Tokens.sidePadding, vertical = PanelTokens.safeVertical),
        horizontalArrangement = Arrangement.spacedBy(PanelTokens.gutter),
    ) {
        Column(Modifier.fillMaxHeight().weight(1f), content = sidebar)
        Column(Modifier.fillMaxHeight().weight(2f), content = content)
    }
}

@Composable
internal fun ColumnScope.PanelIntro(icon: Int, title: String, description: String) {
    val palette = LocalProjectPalette.current
    Spacer(Modifier.weight(1f))
    Box(
        Modifier.size(PanelTokens.symbolBox)
            .background(palette.light, RoundedCornerShape(Tokens.panelRadius)),
        contentAlignment = Alignment.Center,
    ) {
        Image(painterResource(icon), null, Modifier.size(PanelTokens.symbol), colorFilter = ColorFilter.tint(palette.accent))
    }
    Spacer(Modifier.height(PanelTokens.inset))
    BasicText(title, style = PanelTokens.heading)
    Spacer(Modifier.height(Tokens.gap))
    BasicText(description, style = PanelTokens.detail)
    Spacer(Modifier.weight(1f))
}

private sealed interface SettingsItem {
    data class Header(val text: String) : SettingsItem
    data class Toggle(val tile: LauncherTile) : SettingsItem
    data object ResetOrder : SettingsItem
    data object WeatherToggle : SettingsItem
    data object WeatherUnits : SettingsItem
    data object WeatherCity : SettingsItem
    data object BluetoothStatus : SettingsItem
}

/** Настройки погоды в шапке. */
data class WeatherSettings(val enabled: Boolean, val fahrenheit: Boolean, val city: String?, val ipCity: String?)

/** Настройки главного экрана: какие плитки показывать и сброс порядка. */
@Composable
fun SettingsScreen(
    catalog: Catalog,
    onToggleHidden: (LauncherTile) -> Unit,
    onResetOrder: () -> Unit,
    weather: WeatherSettings,
    onToggleWeather: () -> Unit,
    onToggleUnits: () -> Unit,
    onChooseCity: () -> Unit,
    onBluetoothStatus: (() -> Unit)?,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val items = buildList {
        if (onBluetoothStatus != null) add(SettingsItem.BluetoothStatus)
        val headers = mapOf(
            Section.FAVORITES to stringResource(R.string.section_favorites),
            Section.APPS to stringResource(R.string.section_apps),
            Section.PROJECTOR to stringResource(R.string.section_projector),
            Section.MORE to stringResource(R.string.section_more),
        )
        Section.entries.forEach { section ->
            val tiles = catalog.all.filter { it.section == section && it.hideable }
            if (tiles.isNotEmpty()) {
                add(SettingsItem.Header(headers.getValue(section)))
                tiles.forEach { add(SettingsItem.Toggle(it)) }
            }
        }
        add(SettingsItem.Header(stringResource(R.string.settings_weather)))
        add(SettingsItem.WeatherToggle)
        if (weather.enabled) {
            add(SettingsItem.WeatherCity)
            add(SettingsItem.WeatherUnits)
        }
        add(SettingsItem.Header(stringResource(R.string.settings_order)))
        add(SettingsItem.ResetOrder)
    }
    val list = remember { FocusRequester() }
    LaunchedEffect(Unit) { list.requestFocus() }

    SettingsFrame(
        sidebar = {
            PanelIntro(R.drawable.ic_apps, stringResource(R.string.settings_title), stringResource(R.string.settings_hint))
        },
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().focusRequester(list),
            verticalArrangement = Arrangement.spacedBy(PanelTokens.listGap),
        ) {
            items(items, key = { item ->
                when (item) {
                    is SettingsItem.Header -> "h:" + item.text
                    is SettingsItem.Toggle -> item.tile.key
                    SettingsItem.ResetOrder -> "reset"
                    SettingsItem.WeatherToggle -> "weather"
                    SettingsItem.WeatherUnits -> "units"
                    SettingsItem.WeatherCity -> "city"
                    SettingsItem.BluetoothStatus -> "bluetooth"
                }
            }) { item ->
                when (item) {
                    is SettingsItem.Header -> BasicText(
                        item.text,
                        style = PanelTokens.detail.copy(color = LocalProjectPalette.current.accent),
                        modifier = Modifier.padding(start = PanelTokens.inset, top = Tokens.gap, bottom = PanelTokens.listGap),
                    )
                    is SettingsItem.Toggle -> {
                        val shown = item.tile.key !in catalog.hidden
                        FocusRow(onClick = { onToggleHidden(item.tile) }, modifier = Modifier.fillMaxWidth()) { color ->
                            Image(item.tile.image, contentDescription = null, modifier = Modifier.size(PanelTokens.preview))
                            Spacer(Modifier.width(PanelTokens.inset))
                            BasicText(
                                item.tile.title,
                                style = PanelTokens.item.copy(color = color),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            BasicText(
                                stringResource(if (shown) R.string.settings_shown else R.string.settings_hidden),
                                style = PanelTokens.detail.copy(color = color.copy(alpha = if (shown) 1f else PanelTokens.dim)),
                            )
                        }
                    }
                    SettingsItem.WeatherToggle -> ValueRow(
                        title = stringResource(R.string.settings_weather_show),
                        value = stringResource(if (weather.enabled) R.string.settings_shown else R.string.settings_hidden),
                        dimValue = !weather.enabled,
                        onClick = onToggleWeather,
                    )
                    SettingsItem.WeatherCity -> ValueRow(
                        title = stringResource(R.string.settings_weather_city),
                        value = weather.city ?: automaticCity(weather.ipCity),
                        dimValue = false,
                        onClick = onChooseCity,
                        openPage = true,
                    )
                    SettingsItem.WeatherUnits -> ValueRow(
                        title = stringResource(R.string.settings_weather_units),
                        value = stringResource(if (weather.fahrenheit) R.string.units_fahrenheit else R.string.units_celsius),
                        dimValue = false,
                        onClick = onToggleUnits,
                    )
                    SettingsItem.BluetoothStatus -> ValueRow(
                        stringResource(R.string.settings_bluetooth_status), "", false,
                        { onBluetoothStatus?.invoke() }, openPage = true,
                    )
                    SettingsItem.ResetOrder -> FocusRow(onClick = onResetOrder, modifier = Modifier.fillMaxWidth()) { color ->
                        BasicText(stringResource(R.string.settings_reset_order), style = PanelTokens.item.copy(color = color))
                    }
                }
            }
        }
    }
}

@Composable
internal fun ValueRow(
    title: String,
    value: String,
    dimValue: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    openPage: Boolean = false,
) {
    FocusRow(onClick = onClick, modifier = modifier.fillMaxWidth()) { color ->
        BasicText(
            title,
            style = PanelTokens.item.copy(color = color),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (value.isNotEmpty()) {
            BasicText(
                value,
                style = PanelTokens.detail.copy(color = color.copy(alpha = if (dimValue) PanelTokens.dim else 0.85f)),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = Tokens.gap).widthIn(max = PanelTokens.valueLimit),
            )
        }
        if (openPage) {
            Spacer(Modifier.padding(start = PanelTokens.inset).size(Tokens.gap).drawBehind {
                val ink = color.copy(alpha = PanelTokens.dim)
                val tip = Offset(size.width * 0.75f, size.height / 2)
                val stroke = 2.dp.toPx()
                drawLine(ink, Offset(size.width * 0.25f, 0f), tip, stroke, StrokeCap.Round)
                drawLine(ink, tip, Offset(size.width * 0.25f, size.height), stroke, StrokeCap.Round)
            })
        }
    }
}

@Composable
fun automaticCity(ipCity: String?): String =
    if (ipCity == null) stringResource(R.string.city_automatic) else stringResource(R.string.city_automatic_with, ipCity)
