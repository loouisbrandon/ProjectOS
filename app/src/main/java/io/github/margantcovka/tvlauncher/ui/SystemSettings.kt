package io.github.margantcovka.tvlauncher.ui

import android.content.Intent
import android.media.AudioManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import io.github.margantcovka.tvlauncher.R
import io.github.margantcovka.tvlauncher.data.DeviceCapabilities
import io.github.margantcovka.tvlauncher.data.DeviceCapabilities.Panel
import io.github.margantcovka.tvlauncher.data.LauncherTile
import io.github.margantcovka.tvlauncher.data.TileAction

private enum class Category(val title: String, val icon: Int) {
    PROJECTION("Projeção", R.drawable.ic_projection),
    IMAGE("Imagem", R.drawable.ic_tv),
    AUDIO("Áudio", R.drawable.ic_quick_volume),
    NETWORK("Rede", R.drawable.ic_wifi),
    BLUETOOTH("Bluetooth", R.drawable.ic_bluetooth),
    INPUTS("Entradas", R.drawable.ic_hdmi),
    APPS("Aplicativos", R.drawable.ic_apps),
    APPEARANCE("Aparência", R.drawable.ic_quick_appearance),
    SYSTEM("Sistema", R.drawable.ic_settings),
}

private class SystemAction(val title: String, val value: String = "", val openPage: Boolean = true, val run: () -> Unit)

@Composable
internal fun SystemSettings(
    hardware: DeviceCapabilities,
    tiles: List<LauncherTile>,
    wifi: Boolean,
    bluetooth: String,
    openNative: (Intent) -> Unit,
    openTile: (LauncherTile) -> Unit,
    manageApps: () -> Unit,
    appearance: () -> Unit,
    maintenance: () -> Unit,
    performance: String,
    cyclePerformance: () -> Unit,
) {
    var category by rememberSaveable { mutableStateOf(Category.PROJECTION) }
    val available = remember(hardware) { hardware.available() }
    val categories = remember { Category.entries.associateWith { FocusRequester() } }
    val firstAction = remember { FocusRequester() }
    val menu = rememberLazyListState()
    var inActions by remember { mutableStateOf(false) }
    var volume by remember(hardware) { mutableStateOf(hardware.volume()) }
    LaunchedEffect(category) { if (category == Category.AUDIO) volume = hardware.volume() }
    val palette = LocalProjectPalette.current
    val currentCategory = categories.getValue(category)
    LaunchedEffect(Unit) {
        if (menu.layoutInfo.visibleItemsInfo.none { it.index == category.ordinal }) {
            menu.scrollToItem(category.ordinal)
        }
        androidx.compose.runtime.withFrameNanos { }
        currentCategory.requestFocus()
    }
    BackHandler(enabled = inActions) { currentCategory.requestFocus() }
    val actions = buildList<SystemAction> {
        fun native(panel: Panel, title: String, value: String = "") {
            available[panel]?.let { add(SystemAction(title, value) { openNative(it) }) }
        }
        fun inputs() {
            tiles.filter { it.key.startsWith("source:") || it.key == "projector:usb" }.forEach { tile ->
                add(SystemAction(tile.title, if ((tile.action as? TileAction.Input)?.disconnected == true) "Sem sinal" else "") { openTile(tile) })
            }
        }
        when (category) {
            Category.PROJECTION -> native(Panel.PROJECTION, "Zoom, trapézio e orientação")
            Category.IMAGE -> native(Panel.DISPLAY_SOUND, "Tela, modos de imagem e proporção")
            Category.AUDIO -> {
                if (hardware.adjustableVolume) {
                    fun adjust(direction: Int) {
                        hardware.adjustVolume(direction)
                        volume = hardware.volume()
                    }
                    add(SystemAction("Aumentar volume", volume, openPage = false) { adjust(AudioManager.ADJUST_RAISE) })
                    add(SystemAction("Diminuir volume", volume, openPage = false) { adjust(AudioManager.ADJUST_LOWER) })
                    add(SystemAction("Alternar silêncio", openPage = false) { adjust(AudioManager.ADJUST_TOGGLE_MUTE) })
                }
                native(Panel.DISPLAY_SOUND, "Saída e ajustes de áudio")
            }
            Category.NETWORK -> native(Panel.NETWORK, if (wifi) "Wi-Fi conectado" else "Configurar rede", hardware.networkAddress())
            Category.BLUETOOTH -> native(Panel.BLUETOOTH, "Gerenciar dispositivos", bluetooth)
            Category.INPUTS -> {
                inputs()
                add(SystemAction("Android · tela inicial") { openNative(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)) })
            }
            Category.APPS -> {
                add(SystemAction("Aplicativos visíveis e favoritos", run = manageApps))
                tiles.filter { it.action is TileAction.App }.forEach { tile ->
                    add(SystemAction(tile.title) { openTile(tile) })
                }
            }
            Category.APPEARANCE -> {
                add(SystemAction("Temas, fundos e cartões", run = appearance))
                add(SystemAction("Perfil de desempenho", performance, openPage = false, run = cyclePerformance))
                native(Panel.DREAM, "Protetor de tela")
            }
            Category.SYSTEM -> {
                add(SystemAction("Manutenção e diagnóstico", run = maintenance))
                native(Panel.ABOUT, "Sobre o dispositivo", hardware.device())
                native(Panel.LANGUAGE, "Idioma")
                native(Panel.DATE, "Data e hora")
                native(Panel.SYSTEM, "Configurações avançadas")
            }
        }
    }
    SettingsFrame(
        sidebar = {
            BasicText("Configurações", style = PanelTokens.heading)
            Spacer(Modifier.height(PanelTokens.inset))
            LazyColumn(state = menu, verticalArrangement = Arrangement.spacedBy(PanelTokens.listGap)) {
                itemsIndexed(Category.entries, key = { _, item -> item.name }) { _, item ->
                    val active = item == category
                    FocusRow(
                        onClick = { if (actions.isNotEmpty()) firstAction.requestFocus() },
                        unfocused = if (active) palette.accent.copy(alpha = 0.12f) else Color.Transparent,
                        modifier = Modifier.fillMaxWidth()
                            .focusRequester(categories.getValue(item))
                            .onFocusChanged {
                                if (it.isFocused) {
                                    inActions = false
                                    category = item
                                }
                            }
                            .semantics { selected = active }
                            .focusProperties { right = if (actions.isEmpty()) FocusRequester.Cancel else firstAction },
                    ) { text ->
                        val color = if (active && text == Tokens.rowText) palette.accent else text
                        Image(painterResource(item.icon), null, Modifier.size(PanelTokens.categoryIcon), colorFilter = ColorFilter.tint(color))
                        Spacer(Modifier.width(Tokens.gap))
                        BasicText(item.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = PanelTokens.item.copy(color = color))
                    }
                }
            }
        },
    ) {
        key(category) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(PanelTokens.symbol)
                        .background(palette.light, RoundedCornerShape(Tokens.rowRadius)),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(painterResource(category.icon), null, Modifier.size(PanelTokens.categoryIcon),
                        colorFilter = ColorFilter.tint(palette.accent))
                }
                Spacer(Modifier.width(PanelTokens.inset))
                BasicText(category.title, style = PanelTokens.heading)
            }
            Spacer(Modifier.height(PanelTokens.inset))
            if (actions.isEmpty()) {
                BasicText("Nenhum controle compatível encontrado.", style = PanelTokens.detail)
            }
            val actionList = rememberLazyListState()
            LazyColumn(state = actionList, verticalArrangement = Arrangement.spacedBy(PanelTokens.listGap)) {
                itemsIndexed(actions) { index, action ->
                    ValueRow(
                        title = action.title,
                        value = action.value,
                        dimValue = false,
                        onClick = action.run,
                        openPage = action.openPage,
                        modifier = Modifier
                            .then(if (index == actionList.firstVisibleItemIndex) Modifier.focusRequester(firstAction) else Modifier)
                            .onFocusChanged { if (it.isFocused) inActions = true }
                            .focusProperties { left = currentCategory },
                    )
                }
            }
        }
    }
}
