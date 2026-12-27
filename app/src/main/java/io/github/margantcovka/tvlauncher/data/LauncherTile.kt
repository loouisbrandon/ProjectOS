package io.github.margantcovka.tvlauncher.data

import android.content.ComponentName
import android.content.Intent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

/** Раздел главного экрана: приложения, потом источники, потом «Ещё». */
enum class Section { FAVORITES, APPS, PROJECTOR, MORE }

/** Что делает плитка по OK. */
sealed interface TileAction {
    data class App(val component: ComponentName, val category: String) : TileAction
    /** Вход ТВ (HDMI, AV) по id из TvInputManager. */
    data class Input(val inputId: String, val disconnected: Boolean) : TileAction
    /** Явная activity: эфирное ТВ, стандартный домашний экран. */
    data class Activity(val component: ComponentName) : TileAction
    data class Native(val intent: Intent) : TileAction
    /** Системная страница приложения — там можно снова включить отключённый стандартный экран. */
    data class AppDetails(val packageName: String) : TileAction
    data object LauncherSettings : TileAction
}

/** Плитка главного экрана. Все картинки готовятся один раз при загрузке. */
data class LauncherTile(
    val key: String,
    val title: String,
    val section: Section,
    val action: TileAction,
    /** Готовая плитка со скруглёнными углами в размере плитки в фокусе. */
    val image: ImageBitmap,
    /** Размытый фон top shelf: [Images.SHELF_W]×[Images.SHELF_H] пикселей ARGB. */
    val shelf: IntArray,
    /** Меняется, когда плитку надо перерисовать (обновление пакета, подключение входа). */
    val version: Long,
    /** Название уже нарисовано на картинке (входы, «Ещё»): подпись под плиткой не нужна. */
    val labelInImage: Boolean = false,
) {
    /** Плитку можно скрыть: свои настройки и системные всегда остаются, иначе до них не добраться. */
    val hideable: Boolean
        get() = action !is TileAction.LauncherSettings
}

/** Dimensões do cartão em foco e sombra compartilhada entre os itens. */
data class TileSpec(
    val widthPx: Int,
    val heightPx: Int,
    val cornerPx: Float,
    private val shadowBlurPx: Float,
) {
    // O repositório prepara a sombra na primeira carga fora da thread de UI.
    private val shadowData by lazy {
        val (bitmap, margin) = Images.tileShadow(widthPx, heightPx, cornerPx, shadowBlurPx)
        bitmap.asImageBitmap() to margin
    }
    val shadow: ImageBitmap get() = shadowData.first
    val shadowMarginPx: Int get() = shadowData.second
}
