package io.github.margantcovka.tvlauncher.ui

import android.content.Intent
import android.media.AudioManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.margantcovka.tvlauncher.R
import io.github.margantcovka.tvlauncher.data.DeviceCapabilities
import io.github.margantcovka.tvlauncher.data.DeviceCapabilities.Panel
import io.github.margantcovka.tvlauncher.data.LauncherTile

private enum class Category(val title: String, val icon: Int) {
    PROJECTION("Projeção", R.drawable.ic_projection),
    IMAGE("Imagem", R.drawable.ic_display_sound),
    AUDIO("Áudio", R.drawable.ic_display_sound),
    NETWORK("Rede", R.drawable.ic_wifi),
    BLUETOOTH("Bluetooth", R.drawable.ic_bluetooth),
    INPUTS("Entradas", R.drawable.ic_hdmi),
    APPS("Aplicativos", R.drawable.ic_apps),
    APPEARANCE("Aparência", R.drawable.ic_home),
    SYSTEM("Sistema", R.drawable.ic_settings),
}

internal data class SystemAction(val title: String, val value: String = "", val run: () -> Unit)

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
    var category by remember { mutableStateOf(Category.PROJECTION) }
    val available = remember(hardware) { hardware.available() }
    val left = remember { FocusRequester() }
    val right = remember { FocusRequester() }
    val listState = rememberLazyListState()
    var navigation by remember { mutableStateOf(0) }
    var volume by remember(hardware) { mutableStateOf(hardware.volume()) }
    LaunchedEffect(Unit) { left.requestFocus() }
    LaunchedEffect(navigation) {
        if (navigation != 0) {
            listState.scrollToItem(0)
            androidx.compose.runtime.withFrameNanos {}
            runCatching { right.requestFocus() }
        }
    }
    val actions = buildList {
        fun native(panel: Panel, title: String, value: String = "Nativo") {
            available[panel]?.let { add(SystemAction(title, value) { openNative(it) }) }
        }
        fun inputs() {
            tiles.filter { it.key.startsWith("source:") || it.key == "projector:usb" }.forEach { tile ->
                add(SystemAction(tile.title, if (tile.version == 1L) "Sem sinal" else "") { openTile(tile) })
            }
        }
        when (category) {
            Category.PROJECTION -> native(Panel.PROJECTION, "Zoom, trapézio e orientação")
            Category.IMAGE -> native(Panel.DISPLAY_SOUND, "Tela, modos de imagem e proporção")
            Category.AUDIO -> {
                if (hardware.adjustableVolume) {
                    fun adjust(direction: Int) { hardware.adjustVolume(direction); volume = hardware.volume() }
                    add(SystemAction("Aumentar volume", volume) { adjust(AudioManager.ADJUST_RAISE) })
                    add(SystemAction("Diminuir volume", volume) { adjust(AudioManager.ADJUST_LOWER) })
                    add(SystemAction("Alternar silêncio") { adjust(AudioManager.ADJUST_TOGGLE_MUTE) })
                }
                native(Panel.DISPLAY_SOUND, "Saída e ajustes de áudio")
            }
            Category.NETWORK -> native(Panel.NETWORK, if (wifi) "Wi-Fi conectado" else "Configurar rede", hardware.networkAddress().ifBlank { "Nativo" })
            Category.BLUETOOTH -> native(Panel.BLUETOOTH, "Gerenciar dispositivos", bluetooth)
            Category.INPUTS -> {
                inputs()
                add(SystemAction("Android · tela inicial") { openNative(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)) })
            }
            Category.APPS -> {
                add(SystemAction("Gerenciar visibilidade e favoritos", "ProjectOS", manageApps))
                tiles.filter { it.action is io.github.margantcovka.tvlauncher.data.TileAction.App }.forEach { tile ->
                    add(SystemAction(tile.title, "Abrir") { openTile(tile) })
                }
            }
            Category.APPEARANCE -> {
                add(SystemAction("Temas, fundos e cartões", "ProjectOS", appearance))
                add(SystemAction("Perfil de desempenho", performance, cyclePerformance))
                native(Panel.DREAM, "Protetor de tela")
            }
            Category.SYSTEM -> {
                add(SystemAction("Manutenção e diagnóstico", "ProjectOS", maintenance))
                native(Panel.ABOUT, "Sobre o dispositivo", hardware.device())
                native(Panel.LANGUAGE, "Idioma")
                native(Panel.DATE, "Data e hora")
                native(Panel.SYSTEM, "Configurações avançadas")
            }
        }
    }
    Row(Modifier.fillMaxSize().drawBehind { drawRect(Tokens.background) }.padding(horizontal = 40.dp, vertical = 28.dp)) {
        Column(Modifier.width(233.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            BasicText("Configurações", style = panelHeading)
            Spacer(Modifier.size(8.dp))
            Category.entries.forEach { item ->
                FocusRow(
                    onClick = { category = item; navigation++ },
                    modifier = Modifier.fillMaxWidth().then(if (item == Category.PROJECTION) Modifier.focusRequester(left) else Modifier),
                ) { color ->
                    Image(painterResource(item.icon), null, Modifier.size(20.dp), colorFilter = ColorFilter.tint(color))
                    Spacer(Modifier.width(10.dp))
                    BasicText(item.title, maxLines = 1, style = TextStyle(color = if (item == category && color == Tokens.rowText) ColorAccent else color,
                        fontFamily = InterDisplay, fontSize = 17.sp, fontWeight = FontWeight.SemiBold))
                }
            }
        }
        Column(Modifier.weight(1f).padding(start = 32.dp)) {
            BasicText(category.title, style = panelHeading)
            if (actions.isEmpty()) BasicText("Nenhum controle compatível encontrado.", style = TextStyle(color = Tokens.textSecondary, fontSize = 17.sp))
            LazyColumn(state = listState, contentPadding = PaddingValues(vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                itemsIndexed(actions) { index, action ->
                    ValueRow(action.title, action.value, false, action.run,
                        if (index == 0) Modifier.focusRequester(right) else Modifier)
                }
            }
        }
    }
}

internal val panelHeading = TextStyle(color = Tokens.textPrimary, fontSize = 31.sp, fontFamily = InterDisplay, fontWeight = FontWeight.Bold)
private val ColorAccent = androidx.compose.ui.graphics.Color(0xFFEFC994)
