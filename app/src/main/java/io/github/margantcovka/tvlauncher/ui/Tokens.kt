package io.github.margantcovka.tvlauncher.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Cinema Edition. Base 960 × 540 dp, inclusive na saída 720p a 213 dpi. */
object Tokens {
    val background = Color(0xFF080D16)
    val panel = Color(0xFF182130)
    val surface = Color(0x16FFFFFF)
    val hairline = Color(0x30FFFFFF)
    val scrim = Color(0xA300050C)
    val textPrimary = Color(0xFFF8FAFF)
    val textSecondary = Color(0xFFC2CBD8)
    val headerSecondary = Color(0xFFDEE4ED)
    val rowFocused = Color(0xFFF8FAFF)
    val rowText = textPrimary
    val rowTextFocused = Color(0xFF0A1220)
    val panelRadius = 24.dp
    val rowRadius = 14.dp
    val capsule = 32.dp
    val gap = 10.dp
    val iconSize = 18.dp
    val panelTitleSize = 26.sp
    val bodySize = 16.sp
    val captionSize = 13.sp

    const val columns = 5
    val sidePadding = 48.dp
    val headerTop = 25.dp
    val columnGap = 20.dp
    val rowGap = 17.dp
    val tileCorner = 13.dp
    val tileShadowBlur = 10.dp
    val tileLabelSize = 14.sp
    val tileCaption = 26.dp
    val tileInset = 10.dp
    val focusRing = 2.5.dp
    val ringGap = 3.dp
    const val focusedScale = 1.065f
    const val subtleScale = 1.035f
    const val focusMs = 115
    const val subtleMs = 75
    val focusCurve = FastOutSlowInEasing

    val shelfHeight = 265.dp
    val cinemaShelfHeight = 307.dp
    val sectionHeight = 24.dp
    val sectionLabelSize = 17.sp
    val gridBottomPadding = 36.dp
    val shelfTitleSize = 48.sp
    val brandSize = 22.sp
    val dateSize = 15.sp
    val clockSize = 21.sp
    val trayPadding = 15.dp
    val trayRadius = 26.dp
    val trayColor = Color(0xB51C2330)
    val statusColor = Color(0x99080F1C)
}
