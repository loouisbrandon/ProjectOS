package io.github.margantcovka.tvlauncher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import io.github.margantcovka.tvlauncher.R
import io.github.margantcovka.tvlauncher.data.Place
import kotlinx.coroutines.delay

/**
 * Выбор города для погоды: поиск по названию и «Автоматически» (по IP).
 * [search] возвращает null, если сеть недоступна.
 */
@Composable
fun CityScreen(
    automaticLabel: String?,
    search: suspend (String) -> List<Place>?,
    onPick: (Place?) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Place>?>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var fieldFocused by remember { mutableStateOf(false) }
    val field = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    LaunchedEffect(Unit) { runCatching { field.requestFocus() } }
    LaunchedEffect(query) {
        if (query.trim().length < 2) {
            results = emptyList()
            loading = false
            return@LaunchedEffect
        }
        loading = true
        delay(400) // ждём, пока допечатают
        results = search(query)
        loading = false
    }

    val ink = if (fieldFocused) Tokens.rowTextFocused else Tokens.rowText
    SettingsFrame(
        sidebar = {
            PanelIntro(R.drawable.ic_weather_cloudy, stringResource(R.string.city_title), stringResource(R.string.city_hint))
        },
    ) {
        Box(
            Modifier.fillMaxWidth()
                .background(if (fieldFocused) Tokens.rowFocused else Tokens.surface, RoundedCornerShape(Tokens.rowRadius))
                .padding(PanelTokens.inset),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (query.isEmpty()) BasicText(stringResource(R.string.city_search_hint), style = PanelTokens.detail.copy(color = if (fieldFocused) Tokens.rowTextFocused.copy(alpha = PanelTokens.dim) else Tokens.textSecondary))
            BasicTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                textStyle = PanelTokens.item.copy(color = ink),
                cursorBrush = SolidColor(ink),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.moveFocus(FocusDirection.Down) }),
                modifier = Modifier.fillMaxWidth().focusRequester(field).onFocusChanged { fieldFocused = it.isFocused },
            )
        }
        Spacer(Modifier.height(Tokens.gap))
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(PanelTokens.listGap),
        ) {
            item(key = "auto") {
                FocusRow(onClick = { onPick(null) }, modifier = Modifier.fillMaxWidth()) { color ->
                    BasicText(automaticCity(automaticLabel), style = PanelTokens.item.copy(color = color), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            val found = results
            when {
                loading -> item(key = "status") { Status(stringResource(R.string.city_searching)) }
                found == null -> item(key = "status") { Status(stringResource(R.string.city_error)) }
                found.isEmpty() && query.trim().length >= 2 -> item(key = "status") { Status(stringResource(R.string.city_no_results)) }
                else -> itemsIndexed(found, key = { i, place -> "$i:${place.lat},${place.lon}" }) { _, place ->
                    FocusRow(onClick = { onPick(place) }, modifier = Modifier.fillMaxWidth()) { color ->
                        BasicText(place.city, style = PanelTokens.item.copy(color = color), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (place.region.isNotEmpty()) {
                            Spacer(Modifier.width(Tokens.gap))
                            BasicText(
                                place.region,
                                style = PanelTokens.detail.copy(color = color.copy(alpha = PanelTokens.dim)),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Status(text: String) {
    BasicText(text, style = PanelTokens.detail, modifier = Modifier.padding(PanelTokens.inset))
}
