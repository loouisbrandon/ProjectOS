package io.github.margantcovka.tvlauncher.ui

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import io.github.margantcovka.tvlauncher.R
import io.github.margantcovka.tvlauncher.data.ProjectTheme

internal data class ProjectPalette(val base: Color, val accent: Color, val light: Color)

private val cinema = ProjectPalette(Color(0xFF070C14), Color(0xFFFFD39A), Color(0xFF573921))
private val aurora = ProjectPalette(Color(0xFF081527), Color(0xFF9BE8DB), Color(0xFF245669))
private val minimal = ProjectPalette(Color(0xFF101217), Color(0xFFD6DDE6), Color(0xFF16191E))

internal val LocalProjectPalette = staticCompositionLocalOf { cinema }

internal val ProjectTheme.palette: ProjectPalette
    get() = when (this) {
        ProjectTheme.CINEMA -> cinema
        ProjectTheme.AURORA -> aurora
        ProjectTheme.MINIMAL -> minimal
    }

internal val ProjectTheme.title: Int
    get() = when (this) {
        ProjectTheme.CINEMA -> R.string.theme_cinema
        ProjectTheme.AURORA -> R.string.theme_aurora
        ProjectTheme.MINIMAL -> R.string.theme_minimal
    }
