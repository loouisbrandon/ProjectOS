package io.github.margantcovka.tvlauncher.ui

import android.content.Intent
import android.media.AudioManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.margantcovka.tvlauncher.R
import io.github.margantcovka.tvlauncher.data.DeviceCapabilities
import io.github.margantcovka.tvlauncher.data.DeviceCapabilities.Panel
import io.github.margantcovka.tvlauncher.data.LauncherTile
import io.github.margantcovka.tvlauncher.data.ProjectTheme

private data class QuickCard(val title: String, val subtitle: String, val icon: Int, val action: () -> Unit)

@Composable
internal fun ControlCenter(
    hardware: DeviceCapabilities,
    tiles: List<LauncherTile>,
    wifi: Boolean,
    bluetooth: String,
    theme: ProjectTheme,
    openNative: (Intent) -> Unit,
    openTile: (LauncherTile) -> Unit,
    openSettings: () -> Unit,
    openAppearance: () -> Unit,
    performance: String,
    cyclePerformance: () -> Unit,
) {
    val panels = remember(hardware) { hardware.available() }
    val clock by rememberClockText()
    val themeName = stringResource(theme.title)
    val palette = theme.palette
    val first = remember { FocusRequester() }
    var volume by remember(hardware) { mutableStateOf(hardware.volume()) }
    LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
    val cards = buildList {
        fun native(panel: Panel, title: String, subtitle: String, icon: Int) {
            panels[panel]?.let { add(QuickCard(title, subtitle, icon) { openNative(it) }) }
        }
        fun adjust(direction: Int) { hardware.adjustVolume(direction); volume = hardware.volume() }
        native(Panel.NETWORK, "Wi-Fi", if (wifi) "Conectado" else "Desconectado", R.drawable.ic_wifi)
        native(Panel.BLUETOOTH, "Bluetooth", bluetooth, R.drawable.ic_bluetooth)
        if (hardware.adjustableVolume) {
            add(QuickCard("Volume +", volume, R.drawable.ic_display_sound) { adjust(AudioManager.ADJUST_RAISE) })
            add(QuickCard("Volume −", volume, R.drawable.ic_display_sound) { adjust(AudioManager.ADJUST_LOWER) })
            add(QuickCard("Silêncio", "Alternar", R.drawable.ic_display_sound) { adjust(AudioManager.ADJUST_TOGGLE_MUTE) })
        }
        tiles.filter { it.title.startsWith("HDMI", ignoreCase = true) && it.action is io.github.margantcovka.tvlauncher.data.TileAction.Input }
            .forEach { tile -> add(QuickCard(tile.title, "Abrir entrada", R.drawable.ic_hdmi) { openTile(tile) }) }
        native(Panel.USB, "USB", "Navegador de arquivos", R.drawable.ic_usb)
        native(Panel.PROJECTION, "Projeção", "Zoom e trapézio", R.drawable.ic_projection)
        native(Panel.DISPLAY_SOUND, "Imagem e áudio", "Ajustes nativos", R.drawable.ic_display_sound)
        add(QuickCard("Aparência", themeName, R.drawable.ic_home, openAppearance))
        add(QuickCard("Configurações", "Todas as opções", R.drawable.ic_settings, openSettings))
        add(QuickCard("Perfil de desempenho", performance, R.drawable.ic_settings, cyclePerformance))
    }
    Column(Modifier.fillMaxSize().drawBehind { drawRect(palette.base) }.padding(horizontal = 48.dp, vertical = 30.dp)) {
        BasicText("Central de controle", style = panelHeading)
        BasicText("${clock.time}  ·  ProjectOS", style = TextStyle(color = palette.accent, fontFamily = InterDisplay, fontSize = 19.sp))
        LazyVerticalGrid(
            GridCells.Fixed(3),
            contentPadding = PaddingValues(vertical = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            itemsIndexed(cards, key = { _, card -> card.title }) { index, card ->
                FocusRow(onClick = card.action,
                    modifier = Modifier.fillMaxWidth().height(76.dp).then(if (index == 0) Modifier.focusRequester(first) else Modifier)) { color ->
                    Image(painterResource(card.icon), null, Modifier.size(27.dp), colorFilter = ColorFilter.tint(color))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        BasicText(card.title, style = TextStyle(color = color, fontFamily = InterDisplay, fontSize = 18.sp, fontWeight = FontWeight.SemiBold))
                        BasicText(card.subtitle, style = TextStyle(color = color.copy(alpha = 0.72f), fontFamily = InterDisplay, fontSize = 14.sp))
                    }
                }
            }
        }
    }
}
