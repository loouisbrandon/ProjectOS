package io.github.margantcovka.tvlauncher.data

enum class ProjectTheme { CINEMA, AURORA, MINIMAL }
enum class HomeLayout { GRID, ROWS }
enum class CardSize(val fraction: Float) { COMPACT(0.84f), STANDARD(0.94f), LARGE(1f) }
enum class CardLabels { FOCUS, ALWAYS, NONE }
enum class Motion { OFF, SUBTLE, FULL }
enum class PerformanceProfile(val label: String) {
    BALANCED("Equilibrado"), PERFORMANCE("Desempenho"), CINEMA("Cinema");

    fun next() = entries[(ordinal + 1) % entries.size]
}
enum class SectionOrder { APPS_FIRST, INPUTS_FIRST }
enum class ConnectivityState { ON, OFF, UNKNOWN }

data class Appearance(
    val theme: ProjectTheme = ProjectTheme.CINEMA,
    val layout: HomeLayout = HomeLayout.GRID,
    val cardSize: CardSize = CardSize.LARGE,
    val columns: Int = 5,
    val labels: CardLabels = CardLabels.FOCUS,
    val greeting: Boolean = true,
    val clock: Boolean = true,
    val connectivity: Boolean = true,
    val motion: Motion = Motion.OFF,
    val sections: SectionOrder = SectionOrder.APPS_FIRST,
    val performance: PerformanceProfile = PerformanceProfile.BALANCED,
)
