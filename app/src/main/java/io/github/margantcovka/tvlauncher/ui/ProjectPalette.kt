package io.github.margantcovka.tvlauncher.ui

import androidx.compose.ui.graphics.Color
import io.github.margantcovka.tvlauncher.R
import io.github.margantcovka.tvlauncher.data.ProjectTheme

internal data class ProjectPalette(val base: Color, val accent: Color, val light: Color)

private val cinema = ProjectPalette(Color(0xFF08090C), Color(0xFFEFC994), Color(0xFF32231D))
private val aurora = ProjectPalette(Color(0xFF10141F), Color(0xFF9BE8DB), Color(0xFF294C55))
private val minimal = ProjectPalette(Color(0xFF0B0C0E), Color(0xFFD6DDE6), Color(0xFF16191E))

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
