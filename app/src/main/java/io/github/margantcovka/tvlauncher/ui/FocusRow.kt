package io.github.margantcovka.tvlauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick as accessibilityClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics

/** Troca simultânea do texto e do fundo mantém o contraste durante a navegação rápida. */
@Composable
fun FocusRow(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    unfocused: Color = Tokens.surface,
    content: @Composable RowScope.(textColor: Color) -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier
            .onFocusChanged { focused = it.isFocused }
            .semantics(mergeDescendants = true) {
                role = Role.Button
                accessibilityClick {
                    onClick()
                    true
                }
            }
            .remoteClick(onClick)
            .focusable()
            .background(if (focused) Tokens.rowFocused else unfocused, RoundedCornerShape(Tokens.rowRadius))
            .padding(horizontal = PanelTokens.inset, vertical = Tokens.gap),
        verticalAlignment = Alignment.CenterVertically,
    ) { content(if (focused) Tokens.rowTextFocused else Tokens.rowText) }
}
