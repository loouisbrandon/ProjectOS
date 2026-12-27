package io.github.margantcovka.tvlauncher.ui

import android.content.Intent
import android.media.AudioManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.margantcovka.tvlauncher.R
import io.github.margantcovka.tvlauncher.data.DeviceCapabilities
import io.github.margantcovka.tvlauncher.data.DeviceCapabilities.Panel
import io.github.margantcovka.tvlauncher.data.LauncherTile
import io.github.margantcovka.tvlauncher.data.ProjectTheme
import io.github.margantcovka.tvlauncher.data.TileAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val panelWidth = 396.dp
private val controlInset = 18.dp
private val compactHeight = 48.dp
private val detailHeight = 62.dp
private val iconSize = 22.dp
private val controlShape = RoundedCornerShape(Tokens.rowRadius)
private val panelShape = RoundedCornerShape(Tokens.panelRadius)
private val heading = TextStyle(fontFamily = InterDisplay, fontWeight = FontWeight.Bold, fontSize = Tokens.panelTitleSize)
private val label = TextStyle(fontFamily = InterDisplay, fontWeight = FontWeight.SemiBold, fontSize = Tokens.bodySize)
private val detail = TextStyle(fontFamily = InterDisplay, fontWeight = FontWeight.Medium, fontSize = Tokens.captionSize)
private val shortcuts = mapOf(
    "projector:wifi" to Panel.NETWORK,
    "projector:bluetooth" to Panel.BLUETOOTH,
    "projector:usb" to Panel.USB,
    "projector:projection" to Panel.PROJECTION,
    "projector:audio" to Panel.DISPLAY_SOUND,
)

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
    onDismiss: () -> Unit,
) {
    // O catálogo já contém atalhos validados. Resolva ausências fora da thread de desenho.
    val known = remember(tiles) {
        tiles.mapNotNull { tile ->
            val panel = shortcuts[tile.key] ?: return@mapNotNull null
            val action = tile.action as? TileAction.Native ?: return@mapNotNull null
            panel to action.intent
        }.toMap()
    }
    val panels by produceState(known, hardware, known) {
        value = known
        if (known.size < shortcuts.size) {
            value = withContext(Dispatchers.IO) { hardware.available() } + known
        }
    }
    val hdmi = remember(tiles) {
        tiles.filter { tile ->
            val input = tile.action as? TileAction.Input
            input != null && (tile.title.startsWith("HDMI", true) || input.inputId.contains("hdmi", true))
        }
    }
    val first = remember { FocusRequester() }
    val accent = theme.palette.accent
    val spacing = Arrangement.spacedBy(Tokens.gap)
    BackHandler(onBack = onDismiss)
    LaunchedEffect(Unit) { first.requestFocus() }

    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.44f))
            .padding(horizontal = Tokens.sidePadding, vertical = Tokens.headerTop),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Column(
            Modifier.width(panelWidth)
                .focusRequester(first)
                .focusProperties { onExit = { cancelFocusChange() } }
                .focusGroup()
                .onPreviewKeyEvent { event ->
                    if (event.key != Key.Menu) return@onPreviewKeyEvent false
                    if (event.type == KeyEventType.KeyUp) onDismiss()
                    true
                }
                .background(Tokens.panel.copy(alpha = 0.96f), panelShape)
                .border(1.dp, Tokens.hairline, panelShape)
                .padding(controlInset)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = spacing,
        ) {
            ControlHeader(accent)
            if (Panel.NETWORK in panels || Panel.BLUETOOTH in panels) {
                Row(horizontalArrangement = spacing) {
                    panels[Panel.NETWORK]?.let {
                        QuickCard("Wi-Fi", R.drawable.ic_wifi, accent, if (wifi) "Conectado" else "Desconectado") { openNative(it) }
                    }
                    panels[Panel.BLUETOOTH]?.let {
                        QuickCard("Bluetooth", R.drawable.ic_bluetooth, accent, bluetooth) { openNative(it) }
                    }
                }
            }
            if (hardware.adjustableVolume) VolumeControls(hardware, accent)
            // Os rótulos de duas entradas podem coincidir. A ação mantém o ID do fabricante.
            val usb = panels[Panel.USB]
            val inputCount = hdmi.size + if (usb != null) 1 else 0
            for (start in 0 until inputCount step 3) {
                Row(horizontalArrangement = spacing) {
                    for (index in start until minOf(start + 3, inputCount)) {
                        val tile = hdmi.getOrNull(index)
                        if (tile != null) {
                            QuickCard(tile.title, R.drawable.ic_hdmi, accent) { openTile(tile) }
                        } else if (usb != null) {
                            QuickCard("USB", R.drawable.ic_usb, accent) { openNative(usb) }
                        }
                    }
                }
            }
            if (Panel.PROJECTION in panels || Panel.DISPLAY_SOUND in panels) {
                Row(horizontalArrangement = spacing) {
                    panels[Panel.PROJECTION]?.let {
                        QuickCard("Projeção", R.drawable.ic_projection, accent) { openNative(it) }
                    }
                    panels[Panel.DISPLAY_SOUND]?.let {
                        QuickCard("Imagem e áudio", R.drawable.ic_display_sound, accent) { openNative(it) }
                    }
                }
            }
            Row(horizontalArrangement = spacing) {
                QuickCard("Aparência", R.drawable.ic_quick_appearance, accent, stringResource(theme.title), openAppearance)
                QuickCard("Perfil", R.drawable.ic_quick_profile, accent, performance, cyclePerformance)
            }
            Row {
                QuickCard("Configurações", R.drawable.ic_settings, accent, action = openSettings)
            }
        }
    }
}

@Composable
private fun ControlHeader(accent: Color) {
    val clock by rememberClockText()
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        BasicText("Controle rápido", Modifier.weight(1f), style = heading.copy(color = Tokens.textPrimary))
        BasicText(clock.time, style = label.copy(color = accent))
    }
}

@Composable
private fun VolumeControls(hardware: DeviceCapabilities, accent: Color) {
    var level by remember { mutableStateOf("") }
    var muted by remember { mutableStateOf<Boolean?>(null) }
    fun refresh() {
        level = hardware.volume()
        muted = hardware.muted()
    }
    fun adjust(direction: Int) {
        hardware.adjustVolume(direction)
        refresh()
    }
    LifecycleResumeEffect(hardware) {
        refresh()
        onPauseOrDispose {}
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Tokens.gap)) {
        VolumeStep("−", "Diminuir volume") { adjust(AudioManager.ADJUST_LOWER) }
        val icon = if (muted == true) R.drawable.ic_quick_mute else R.drawable.ic_quick_volume
        val action = when (muted) {
            true -> "Ativar som"
            false -> "Silenciar"
            null -> "Alternar silêncio"
        }
        QuickCard("Volume  $level", icon, accent, action) { adjust(AudioManager.ADJUST_TOGGLE_MUTE) }
        VolumeStep("+", "Aumentar volume") { adjust(AudioManager.ADJUST_RAISE) }
    }
}

@Composable
private fun VolumeStep(sign: String, description: String, action: () -> Unit) {
    ControlButton(Modifier.size(detailHeight).semantics { contentDescription = description }, action) { color ->
        BasicText(sign, style = heading.copy(color = color))
    }
}

@Composable
private fun RowScope.QuickCard(title: String, icon: Int, accent: Color, value: String? = null, action: () -> Unit) {
    val height = if (value == null) compactHeight else detailHeight
    ControlButton(Modifier.weight(1f).heightIn(min = height), action) { color ->
        Row(
            Modifier.padding(horizontal = Tokens.gap, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Tokens.gap),
        ) {
            val tint = if (color == Tokens.rowTextFocused) color else accent
            Image(painterResource(icon), null, Modifier.size(iconSize), colorFilter = ColorFilter.tint(tint))
            Column {
                BasicText(title, style = label.copy(color = color), maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (value != null) {
                    BasicText(value, style = detail.copy(color = color.copy(alpha = 0.8f)), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun ControlButton(modifier: Modifier, action: () -> Unit, content: @Composable (Color) -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier.onFocusChanged { focused = it.isFocused }
            .semantics(mergeDescendants = true) {
                role = Role.Button
                onClick {
                    action()
                    true
                }
            }
            .remoteClick(action)
            .focusable()
            .background(if (focused) Tokens.rowFocused else Tokens.surface, controlShape),
        contentAlignment = Alignment.Center,
    ) {
        content(if (focused) Tokens.rowTextFocused else Tokens.rowText)
    }
}
