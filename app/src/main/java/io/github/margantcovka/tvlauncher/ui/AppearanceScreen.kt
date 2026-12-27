package io.github.margantcovka.tvlauncher.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.margantcovka.tvlauncher.R
import io.github.margantcovka.tvlauncher.data.Appearance
import io.github.margantcovka.tvlauncher.data.Background
import io.github.margantcovka.tvlauncher.data.Motion
import io.github.margantcovka.tvlauncher.data.ProjectTheme

private data class Option(val label: Int, val value: String, val change: () -> Unit)

@Composable
fun AppearanceScreen(
    appearance: Appearance,
    background: Background,
    hasWallpaper: Boolean,
    weatherEnabled: Boolean,
    onAppearance: (Appearance) -> Unit,
    onBackground: (Background) -> Unit,
    onWallpaper: () -> Unit,
    onToggleWeather: () -> Unit,
    onSettings: () -> Unit,
) {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
    val modes = if (hasWallpaper) Background.entries else listOf(Background.DYNAMIC, Background.SOLID)
    val options = listOf(
        Option(R.string.appearance_theme, stringResource(appearance.theme.title)) {
            val theme = appearance.theme.next()
            onAppearance(appearance.copy(theme = theme))
            if (background != Background.CUSTOM) {
                onBackground(if (theme == ProjectTheme.MINIMAL) Background.SOLID else Background.DYNAMIC)
            }
        },
        Option(R.string.settings_background, stringResource(when (background) {
            Background.DYNAMIC -> R.string.background_dynamic
            Background.SOLID -> R.string.background_solid
            Background.CUSTOM -> R.string.background_custom
        })) { onBackground(modes[(modes.indexOf(background) + 1) % modes.size]) },
        Option(R.string.settings_wallpaper, "", onWallpaper),
        Option(R.string.appearance_layout, stringResource(if (appearance.layout.ordinal == 0) R.string.appearance_grid else R.string.appearance_rows)) {
            onAppearance(appearance.copy(layout = appearance.layout.next()))
        },
        Option(R.string.appearance_card_size, stringResource(listOf(R.string.appearance_compact, R.string.appearance_standard, R.string.appearance_large)[appearance.cardSize.ordinal])) {
            onAppearance(appearance.copy(cardSize = appearance.cardSize.next()))
        },
        Option(R.string.appearance_columns, appearance.columns.toString()) {
            onAppearance(appearance.copy(columns = if (appearance.columns == 6) 4 else appearance.columns + 1))
        },
        Option(R.string.appearance_labels, stringResource(listOf(R.string.appearance_focus_label, R.string.appearance_always, R.string.appearance_off)[appearance.labels.ordinal])) {
            onAppearance(appearance.copy(labels = appearance.labels.next()))
        },
        Option(R.string.appearance_greeting, toggleLabel(appearance.greeting)) {
            onAppearance(appearance.copy(greeting = !appearance.greeting))
        },
        Option(R.string.appearance_clock, toggleLabel(appearance.clock)) {
            onAppearance(appearance.copy(clock = !appearance.clock))
        },
        Option(R.string.appearance_connectivity, toggleLabel(appearance.connectivity)) {
            onAppearance(appearance.copy(connectivity = !appearance.connectivity))
        },
        Option(R.string.settings_weather_show, toggleLabel(weatherEnabled), onToggleWeather),
        Option(R.string.appearance_motion, stringResource(when (appearance.motion) {
            Motion.OFF -> R.string.appearance_off
            Motion.SUBTLE -> R.string.appearance_subtle
            Motion.FULL -> R.string.appearance_full
        })) { onAppearance(appearance.copy(motion = appearance.motion.next())) },
        Option(R.string.appearance_sections, stringResource(if (appearance.sections.ordinal == 0) R.string.appearance_apps_first else R.string.appearance_inputs_first)) {
            onAppearance(appearance.copy(sections = appearance.sections.next()))
        },
        Option(R.string.appearance_manage, "", onSettings),
    )
    val palette = appearance.theme.palette
    Row(Modifier.fillMaxSize().drawBehind { drawRect(palette.base) }) {
        Column(Modifier.fillMaxHeight().width(290.dp).padding(start = Tokens.sidePadding, end = 20.dp, top = 56.dp)) {
            BasicText("ProjectOS", style = TextStyle(color = palette.accent, fontFamily = InterDisplay, fontSize = 17.sp))
            BasicText(stringResource(R.string.appearance_title), style = TextStyle(color = Tokens.textPrimary, fontFamily = InterDisplay, fontSize = 37.sp, fontWeight = FontWeight.Bold))
            BasicText(stringResource(R.string.appearance_hint), modifier = Modifier.padding(top = 20.dp),
                style = TextStyle(color = Tokens.headerSecondary, fontFamily = InterDisplay, fontSize = 16.sp, lineHeight = 21.sp))
        }
        LazyColumn(
            Modifier.fillMaxHeight().weight(1f),
            contentPadding = PaddingValues(top = 48.dp, bottom = 40.dp, end = Tokens.sidePadding),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            items(options, key = { it.label }) { option ->
                ValueRow(stringResource(option.label), option.value, false, option.change,
                    if (option.label == R.string.appearance_theme) Modifier.focusRequester(first) else Modifier)
            }
        }
    }
}

private inline fun <reified T : Enum<T>> T.next(): T {
    val values = enumValues<T>()
    return values[(ordinal + 1) % values.size]
}

@Composable
private fun toggleLabel(value: Boolean): String =
    stringResource(if (value) R.string.settings_shown else R.string.appearance_off)
