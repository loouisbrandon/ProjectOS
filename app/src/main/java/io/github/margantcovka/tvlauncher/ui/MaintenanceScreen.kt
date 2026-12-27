package io.github.margantcovka.tvlauncher.ui

import android.content.ActivityNotFoundException
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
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
    var page by rememberSaveable { mutableIntStateOf(0) }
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
                Toast.makeText(context, if (saved) "Relatório salvo" else "Falha ao salvar o relatório", Toast.LENGTH_SHORT).show()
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
    LaunchedEffect(confirm) { if (!confirm) focus.requestFocus() }
    val pages = remember(metrics) { metrics.chunked(6) }
    val palette = LocalProjectPalette.current
    SettingsFrame(
        sidebar = {
            BasicText("Manutenção", style = PanelTokens.heading)
            Spacer(Modifier.height(PanelTokens.inset))
            Column(verticalArrangement = Arrangement.spacedBy(PanelTokens.listGap)) {
                ValueRow("Próxima página", "${page + 1}/${pages.size.coerceAtLeast(1)}", false,
                    { if (pages.isNotEmpty()) page = (page + 1) % pages.size }, Modifier.focusRequester(focus))
                if (onStorage != null) ValueRow("Armazenamento", "", false, onStorage, openPage = true)
                if (onNetwork != null) ValueRow("Diagnóstico de rede", "", false, onNetwork, openPage = true)
                ValueRow("Gerenciar aplicativos", "", false, onApps, openPage = true)
                ValueRow("Exportar diagnóstico", "", false, {
                    if (metrics.isNotEmpty()) {
                        try {
                            exporter.launch("projectos-diagnostico.txt")
                        } catch (_: ActivityNotFoundException) {
                            Toast.makeText(context, "Seletor de arquivos indisponível", Toast.LENGTH_SHORT).show()
                        }
                    }
                }, openPage = true)
                ValueRow("Redefinir aparência", "", false, { confirm = true }, openPage = true)
            }
        },
    ) {
        val title = when (page) {
            0 -> "Dispositivo e CPU"
            1 -> "Memória e armazenamento"
            else -> "Temperatura"
        }
        BasicText(title, style = PanelTokens.heading)
        Spacer(Modifier.height(PanelTokens.inset))
        if (pages.isEmpty()) {
            BasicText("Coletando métricas…", style = PanelTokens.detail)
        } else {
            Column(
                Modifier.fillMaxWidth()
                    .background(Tokens.surface, RoundedCornerShape(Tokens.panelRadius))
                    .padding(horizontal = PanelTokens.inset, vertical = Tokens.gap),
            ) {
                val readings = pages[page.coerceAtMost(pages.lastIndex)]
                readings.forEachIndexed { index, (label, value) ->
                    if (index > 0) {
                        Spacer(Modifier.fillMaxWidth().height(PanelTokens.divider).background(Tokens.hairline))
                    }
                    Column(Modifier.padding(vertical = Tokens.gap)) {
                        BasicText(label, style = PanelTokens.caption.copy(color = palette.accent))
                        BasicText(
                            value.ifBlank { "Indisponível" },
                            style = PanelTokens.item,
                            maxLines = if (readings.size <= 2) 6 else 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
    if (confirm) TileMenu(
        "Redefinir somente a aparência?",
        listOf(
            MenuOption("Cancelar") { confirm = false },
            MenuOption("Redefinir") {
                onResetAppearance()
                confirm = false
            },
        ),
        onDismiss = { confirm = false },
    )
}
