package io.github.margantcovka.tvlauncher.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.onClick as accessibilityClick
import androidx.compose.ui.semantics.onLongClick as accessibilityHold
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import io.github.margantcovka.tvlauncher.Debug
import io.github.margantcovka.tvlauncher.data.Appearance
import io.github.margantcovka.tvlauncher.data.CardLabels
import io.github.margantcovka.tvlauncher.data.Motion
import io.github.margantcovka.tvlauncher.data.LauncherTile
import io.github.margantcovka.tvlauncher.data.TileSpec
import kotlin.math.roundToInt

private val labelStyle = TextStyle(
    color = Tokens.textPrimary,
    fontSize = Tokens.tileLabelSize,
    fontFamily = InterDisplay,
    fontWeight = FontWeight.Medium,
    textAlign = TextAlign.Center,
)

/** Focus and reorder use an immediate outline and a pre-rendered shadow. */
@Composable
fun Tile(
    tile: LauncherTile,
    spec: TileSpec,
    measurer: TextMeasurer,
    appearance: Appearance,
    moving: Boolean,
    /** Позиция в сетке: при перестановке смена позиции прокручивает плитку в видимую область. */
    position: Int,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val palette = appearance.theme.palette
    val fast = appearance.performance == io.github.margantcovka.tvlauncher.data.PerformanceProfile.PERFORMANCE
    val motion = when {
        fast -> Motion.OFF
        appearance.performance == io.github.margantcovka.tvlauncher.data.PerformanceProfile.CINEMA &&
            appearance.motion == Motion.OFF -> Motion.SUBTLE
        else -> appearance.motion
    }
    val animated = if (motion == Motion.OFF) null else animateFloatAsState(
        targetValue = if (focused || moving) {
            if (motion == Motion.SUBTLE) Tokens.subtleScale else Tokens.focusedScale
        } else 1f,
        animationSpec = tween(if (motion == Motion.SUBTLE) Tokens.subtleMs else Tokens.focusMs, easing = Tokens.focusCurve),
        label = "card focus",
    )
    val requester = remember { BringIntoViewRequester() }
    if (moving) LaunchedEffect(position) { requester.bringIntoView() }

    val labelHeight = if (appearance.labels == CardLabels.NONE) 6.dp else Tokens.tileCaption
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Box(
            Modifier.fillMaxWidth(appearance.cardSize.fraction)
                .padding(bottom = labelHeight)
                .aspectRatio(16f / 9f)
                .bringIntoViewRequester(requester)
                .onFocusChanged {
                    focused = it.isFocused
                    if (it.isFocused) onFocused()
                }
                .remoteClick(onClick, onLongClick)
                .semantics {
                    contentDescription = tile.title
                    role = Role.Button
                    accessibilityClick { onClick(); true }
                    accessibilityHold { onLongClick(); true }
                }
                .focusable()
                .drawWithCache {
                    val imageSize = IntSize(size.width.roundToInt(), size.height.roundToInt())
                    val showLabel = !tile.labelInImage && appearance.labels != CardLabels.NONE && !Debug.off(Debug.NO_LABELS)
                    val label by lazy(LazyThreadSafetyMode.NONE) {
                        measurer.measure(tile.title, labelStyle, overflow = TextOverflow.Ellipsis,
                            maxLines = 1, constraints = Constraints.fixedWidth(imageSize.width))
                    }
                    val labelOffset = Offset(0f, size.height + 9.dp.toPx())
                    val stroke = Tokens.focusRing.toPx()
                    val outside = Tokens.ringGap.toPx() + stroke / 2
                    val outlineTop = Offset(-outside, -outside)
                    val outlineSize = Size(size.width + 2 * outside, size.height + 2 * outside)
                    val k = size.width / spec.widthPx
                    val corner = CornerRadius(spec.cornerPx * k + outside)
                    val outline = Stroke(stroke)
                    val margin = spec.shadowMarginPx * k
                    val shadowOffset = IntOffset(-margin.roundToInt(), -margin.roundToInt())
                    val shadowSize = IntSize((size.width + 2 * margin).roundToInt(), (size.height + 2 * margin).roundToInt())
                    onDrawBehind {
                        val selected = focused || moving
                        val zoom = when {
                            Debug.off(Debug.NO_SCALE) -> 1f
                            fast -> if (selected) Tokens.subtleScale else 1f
                            else -> animated?.value ?: if (selected) Tokens.focusedScale else 1f
                        }
                        scale(zoom) {
                            if (selected && !fast && !Debug.off(Debug.NO_SHADOW)) {
                                drawImage(spec.shadow, dstOffset = shadowOffset, dstSize = shadowSize, filterQuality = FilterQuality.Low)
                            }
                            if (!Debug.off(Debug.NO_TILES)) drawImage(
                                tile.image, dstSize = imageSize, filterQuality = FilterQuality.Low,
                            )
                            if (selected) {
                                drawRoundRect(if (moving) palette.accent else Tokens.rowFocused, outlineTop, outlineSize, corner, style = outline)
                            }
                        }
                        if (showLabel && (selected || appearance.labels == CardLabels.ALWAYS)) {
                            drawText(label, topLeft = labelOffset)
                        }
                    }
                },
        )
    }
}
