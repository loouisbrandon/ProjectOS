package io.github.margantcovka.tvlauncher.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.github.margantcovka.tvlauncher.data.DeviceDiagnostics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun MaintenanceScreen(onStorage: (() -> Unit)?, onNetwork: (() -> Unit)?, onApps: () -> Unit, onResetAppearance: () -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val diagnostics = remember(context) { DeviceDiagnostics(context) }
    val scope = rememberCoroutineScope()
    var metrics by remember { mutableStateOf(emptyList<Pair<String, String>>()) }
    var page by remember { mutableIntStateOf(0) }
    var confirm by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) {
            val report = metrics.joinToString("\n", prefix = "ProjectOS · diagnóstico\n") { "${it.first}: ${it.second}" }
            scope.launch {
                val saved = withContext(Dispatchers.IO) {
                    runCatching {
                        val stream = context.contentResolver.openOutputStream(uri) ?: return@runCatching false
                        stream.bufferedWriter().use { it.write(report) }
                        true
                    }.getOrDefault(false)
                }
                android.widget.Toast.makeText(context, if (saved) "Relatório salvo" else "Falha ao salvar o relatório", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }
    LaunchedEffect(lifecycle, diagnostics) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                metrics = withContext(Dispatchers.IO) { diagnostics.sample() }
                delay(2500)
            }
        }
    }
    LaunchedEffect(confirm) { if (!confirm) { androidx.compose.runtime.withFrameNanos {}; runCatching { focus.requestFocus() } } }
    val pages = metrics.chunked(6)
    Row(Modifier.fillMaxSize().drawBehind { drawRect(Tokens.background) }.padding(horizontal = 40.dp, vertical = 28.dp)) {
        Column(Modifier.width(280.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            BasicText("Manutenção", style = panelHeading)
            ValueRow("Próxima página", "${page + 1}/${pages.size.coerceAtLeast(1)}", false,
                { if (pages.isNotEmpty()) page = (page + 1) % pages.size }, Modifier.focusRequester(focus))
            if (onStorage != null) ValueRow("Armazenamento", "", false, onStorage, Modifier)
            if (onNetwork != null) ValueRow("Diagnóstico de rede", "", false, onNetwork, Modifier)
            ValueRow("Gerenciar aplicativos", "", false, onApps, Modifier)
            ValueRow("Exportar diagnóstico", "", false, {
                if (metrics.isNotEmpty()) exporter.launch("projectos-diagnostico.txt")
            }, Modifier)
            ValueRow("Redefinir aparência", "", false, { confirm = true }, Modifier)
        }
        Column(Modifier.weight(1f).padding(start = 30.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            BasicText("Painel do dispositivo", style = panelHeading)
            if (pages.isEmpty()) BasicText("Coletando métricas…", style = TextStyle(color = Tokens.textSecondary))
            pages.getOrNull(page).orEmpty().forEach { (label, value) ->
                Column(Modifier.fillMaxWidth()) {
                    BasicText(label, style = TextStyle(color = Tokens.textSecondary, fontFamily = InterDisplay, fontSize = 14.sp))
                    BasicText(value, style = TextStyle(color = Tokens.textPrimary, fontFamily = InterDisplay, fontSize = 19.sp))
                }
            }
        }
    }
    if (confirm) TileMenu(
        "Redefinir somente a aparência?",
        listOf(MenuOption("Cancelar") { confirm = false }, MenuOption("Redefinir") { onResetAppearance(); confirm = false }),
        onDismiss = { confirm = false },
    )
}
