package io.github.margantcovka.tvlauncher.ui

import io.github.margantcovka.tvlauncher.data.Weather
import io.github.margantcovka.tvlauncher.R
import androidx.compose.ui.res.stringResource
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.graphicsLayer
import io.github.margantcovka.tvlauncher.data.PerformanceProfile
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.margantcovka.tvlauncher.data.Catalog
import io.github.margantcovka.tvlauncher.data.Background
import io.github.margantcovka.tvlauncher.data.Appearance
import io.github.margantcovka.tvlauncher.data.ConnectivityState
import io.github.margantcovka.tvlauncher.data.HomeLayout
import io.github.margantcovka.tvlauncher.data.ProjectTheme
import io.github.margantcovka.tvlauncher.data.SectionOrder
import androidx.compose.ui.graphics.ImageBitmap
import io.github.margantcovka.tvlauncher.data.LauncherTile
import io.github.margantcovka.tvlauncher.data.Section
import io.github.margantcovka.tvlauncher.data.TileAction
import io.github.margantcovka.tvlauncher.data.TileSpec
import kotlinx.coroutines.launch

private val sectionStyle = TextStyle(color = Tokens.textPrimary, fontSize = Tokens.sectionLabelSize, fontFamily = InterDisplay, fontWeight = FontWeight.SemiBold)

/** Перестановка: раздел, текущий порядок его видимых плиток и перемещаемая плитка. */
private class MoveState(val section: Section, val keys: SnapshotStateList<String>, val original: List<String>, val key: String)

/**
 * Домашний экран: сверху top shelf (размытый фон выбранной плитки и её название),
 * ниже сетка по 5 плиток — приложения, источники, «Ещё». Уход ниже первой строки
 * сдвигает сетку поверх top shelf. Удержание OK открывает меню плитки.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    catalog: Catalog?,
    spec: TileSpec,
    isHome: Boolean,
    controlOpen: Boolean,
    homePresses: Int,
    weather: Weather?,
    background: Background,
    wallpaper: ImageBitmap?,
    appearance: Appearance,
    wifiConnected: Boolean,
    bluetoothState: ConnectivityState?,
    onAppearance: () -> Unit,
    onControlCenter: () -> Unit,
    onOpen: (LauncherTile) -> Unit,
    onAppInfo: (LauncherTile) -> Unit,
    onHide: (LauncherTile) -> Unit,
    onFavorite: (LauncherTile) -> Unit,
    onReorder: (Section, List<String>) -> Unit,
) {
    val gridState = rememberLazyGridState()
    val topRowState = rememberLazyListState()
    val tileTextMeasurer = rememberTextMeasurer(cacheSize = 32)
    val scope = rememberCoroutineScope()
    val settingsFocus = remember { FocusRequester() }
    val controlsFocus = remember { FocusRequester() }
    var returnToControls by remember { mutableStateOf(false) }
    val requesters = remember { HashMap<String, FocusRequester>() }
    fun requester(key: String) = requesters.getOrPut(key) { FocusRequester() }

    var focusedKey by remember { mutableStateOf<String?>(null) }
    var menuTile by remember { mutableStateOf<LauncherTile?>(null) }
    var moving by remember { mutableStateOf<MoveState?>(null) }
    /** Ключ плитки, на которую вернуть фокус после меню, скрытия или Home. */
    var restoreFocus by remember { mutableStateOf<String?>(null) }
    var restoreRequest by remember { mutableIntStateOf(0) }

    val move = moving
    val order = remember(appearance.sections) {
        if (appearance.sections == SectionOrder.INPUTS_FIRST) {
            listOf(Section.FAVORITES, Section.PROJECTOR, Section.APPS, Section.MORE)
        } else Section.entries
    }
    val sections = remember(catalog, order, move, move?.keys?.toList()) {
        order.mapNotNull { section ->
            val visible = catalog?.visible(section).orEmpty()
            val tiles = if (move != null && move.section == section) {
                val byKey = visible.associateBy { it.key }
                move.keys.mapNotNull { byKey[it] }
            } else visible
            if (tiles.isEmpty()) null else section to tiles
        }
    }
    val rows = appearance.layout == HomeLayout.ROWS
    val columns = appearance.columns
    val shelfHeight = if (appearance.theme == ProjectTheme.CINEMA && background != Background.SOLID)
        Tokens.cinemaShelfHeight else Tokens.shelfHeight
    val firstRow = remember(sections, rows, columns) {
        val first = sections.firstOrNull()?.second.orEmpty()
        if (rows) first else first.take(columns)
    }
    val firstByKey = remember(firstRow) { firstRow.associateBy { it.key } }
    val selected = remember(firstRow) { { firstByKey[focusedKey] ?: firstRow.firstOrNull() } }
    val headerInset = with(LocalDensity.current) { Tokens.rowGap.roundToPx() }
    // Uma única janela cobre a capa e a primeira página do catálogo. Na troca,
    // mover o nó existente evita recompor e medir duas fileiras em pleno foco.
    val page = if (!rows && appearance.performance == PerformanceProfile.PERFORMANCE)
        with(LocalDensity.current) { (shelfHeight - Tokens.rowGap).roundToPx() } else 0
    var expanded by remember(page) { mutableStateOf(false) }
    val atTop = remember(page) {
        derivedStateOf { !expanded && gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0 }
    }
    val defaultScroll = LocalBringIntoViewSpec.current
    val scrollSpec = remember(defaultScroll, rows, headerInset, page) {
        object : BringIntoViewSpec {
            override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float =
                when {
                    // Na grade, a passagem entre capa e catálogo é explícita. O centramento
                    // automático da TV iniciaria outra rolagem e cortaria o título.
                    !rows && atTop.value -> 0f
                    !rows && offset >= page + headerInset && offset + size + headerInset <= containerSize -> 0f
                    page > 0 -> defaultScroll.calculateScrollDistance(offset - page, size, containerSize - page)
                    rows && atTop.value && offset >= 0 && offset + size <= containerSize -> 0f
                    else -> defaultScroll.calculateScrollDistance(offset, size, containerSize)
                }
        }
    }

    fun focus(key: String?) {
        restoreFocus = key
        restoreRequest++
    }
    LaunchedEffect(restoreRequest) {
        if (restoreRequest == 0) return@LaunchedEffect
        withFrameNanos { } // дать плиткам снова стать фокусируемыми
        val key = restoreFocus ?: firstRow.firstOrNull()?.key ?: return@LaunchedEffect
        if (runCatching { requester(key).requestFocus() }.getOrDefault(false)) return@LaunchedEffect
        gridState.scrollToItem(0)
        if (rows && firstRow.isNotEmpty()) topRowState.scrollToItem(0)
        withFrameNanos { }
        firstRow.firstOrNull()?.let { runCatching { requester(it.key).requestFocus() } }
    }
    LaunchedEffect(sections) {
        val visible = sections.flatMap { it.second }.mapTo(hashSetOf()) { it.key }
        requesters.keys.retainAll(visible)
        if (!controlOpen && focusedKey != null && focusedKey !in visible && restoreFocus !in visible) focus(null)
    }

    fun backToTop() {
        menuTile = null
        moving = null
        scope.launch {
            expanded = false
            gridState.scrollToItem(0)
            if (rows && firstRow.isNotEmpty()) topRowState.scrollToItem(0)
            focus(null)
        }
    }

    fun finishMove(save: Boolean) {
        val move = moving ?: return
        moving = null
        if (save && move.keys.toList() != move.original) onReorder(move.section, move.keys.toList())
        focus(move.key)
    }

    fun shift(delta: Int, clamp: Boolean) {
        val move = moving ?: return
        val from = move.keys.indexOf(move.key)
        var to = from + delta
        if (clamp) to = to.coerceIn(0, move.keys.lastIndex)
        if (to == from || to !in move.keys.indices) return
        move.keys.removeAt(from)
        move.keys.add(to, move.key)
    }

    val renderTile: @Composable (LauncherTile, Int) -> Unit = { tile, index ->
        Tile(
            tile = tile, spec = spec, measurer = tileTextMeasurer,
            appearance = appearance,
            moving = moving?.key == tile.key, position = index,
            onFocused = {
                returnToControls = false
                focusedKey = tile.key
                // A mudança de página tem uma posição estável e não dispara uma mola longa.
                if (!atTop.value && tile.key in firstByKey) {
                    expanded = false
                    if (gridState.canScrollBackward) gridState.requestScrollToItem(0)
                } else if (atTop.value && tile.key !in firstByKey) {
                    if (page > 0) expanded = true else gridState.requestScrollToItem(1, -headerInset)
                }
            },
            onClick = { onOpen(tile) },
            onLongClick = { menuTile = tile },
            modifier = Modifier.focusRequester(requester(tile.key))
                .focusProperties {
                    if (tile.section == sections.firstOrNull()?.first && (rows || index < columns)) {
                        up = if (!rows && index > columns / 2) controlsFocus else settingsFocus
                    }
                },
        )
    }
    val rowInset = Tokens.tileInset
    val rowTileWidth = (LocalConfiguration.current.screenWidthDp.dp - (Tokens.sidePadding + rowInset) * 2 -
        Tokens.columnGap * (columns - 1)) / columns

    // Фокус на первую плитку, когда список впервые загрузился.
    val hasTiles = sections.isNotEmpty()
    var overlayWasOpen by remember { mutableStateOf(false) }
    LaunchedEffect(hasTiles, controlOpen) {
        if (!controlOpen && hasTiles) {
            if (overlayWasOpen && returnToControls) controlsFocus.requestFocus()
            else if (overlayWasOpen || focusedKey == null) focus(focusedKey)
        }
        overlayWasOpen = controlOpen
    }
    // Повторное нажатие Home на домашнем экране возвращает в начало.
    LaunchedEffect(homePresses) { if (homePresses > 0) backToTop() }
    val offsetX by remember { derivedStateOf { topRowState.firstVisibleItemIndex != 0 || topRowState.firstVisibleItemScrollOffset != 0 } }
    HomeBackHandler(
        enabled = !controlOpen && menuTile == null && moving == null,
        isHome = isHome,
        away = { !atTop.value || (rows && offsetX) },
        onReturn = ::backToTop,
    )

    Box(
        Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { event ->
                if (event.key == Key.Menu && moving == null && menuTile == null) {
                    if (event.type == KeyEventType.KeyUp) {
                        returnToControls = false
                        onControlCenter()
                    }
                    return@onPreviewKeyEvent true
                }
                if (moving == null) return@onPreviewKeyEvent false
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent event.key != Key.Back
                if (event.nativeKeyEvent.repeatCount > 0 && event.key in confirmKeys) return@onPreviewKeyEvent true
                when (event.key) {
                    Key.DirectionLeft -> shift(-1, clamp = false)
                    Key.DirectionRight -> shift(1, clamp = false)
                    Key.DirectionUp -> if (!rows) shift(-columns, clamp = true)
                    Key.DirectionDown -> if (!rows) shift(columns, clamp = true)
                    in confirmKeys -> finishMove(save = true)
                    Key.Back -> finishMove(save = false)
                    else -> return@onPreviewKeyEvent false
                }
                true
            },
    ) {
        ShelfBackdrop(selected, { atTop.value }, background, wallpaper, appearance, shelfHeight)

        when {
            catalog == null -> Unit
            sections.isEmpty() -> BasicText(
                stringResource(R.string.no_apps),
                style = TextStyle(color = Tokens.textSecondary, fontFamily = InterDisplay),
                modifier = Modifier.align(Alignment.Center),
            )
            else -> CompositionLocalProvider(LocalBringIntoViewSpec provides scrollSpec) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    state = gridState,
                    contentPadding = PaddingValues(start = Tokens.sidePadding, end = Tokens.sidePadding, bottom = Tokens.gridBottomPadding),
                    horizontalArrangement = Arrangement.spacedBy(Tokens.columnGap),
                    verticalArrangement = Arrangement.spacedBy(Tokens.rowGap),
                    modifier = Modifier.fillMaxSize().then(
                        if (page == 0) Modifier else Modifier.layout { measurable, bounds ->
                            val height = bounds.maxHeight + page
                            val child = measurable.measure(bounds.copy(minHeight = height, maxHeight = height))
                            layout(bounds.maxWidth, bounds.maxHeight) { child.place(0, 0) }
                        }.graphicsLayer { translationY = if (expanded) -page.toFloat() else 0f },
                    ),
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }, contentType = "shelf") {
                        TopShelf(
                            selected, weather, appearance, wifiConnected, bluetoothState,
                            shelfHeight - Tokens.rowGap, settingsFocus, controlsFocus,
                            returnFocus = { selected()?.let { requester(it.key) } ?: FocusRequester.Default },
                            onSettings = onAppearance,
                            onControl = { returnToControls = true; onControlCenter() },
                        )
                    }
                    sections.forEach { (section, tiles) ->
                        item(key = "label:$section", span = { GridItemSpan(maxLineSpan) }, contentType = "label") {
                            BasicText(sectionTitle(section), style = sectionStyle, modifier = Modifier.height(Tokens.sectionHeight).padding(top = 4.dp))
                        }
                        if (rows) {
                            item(key = "row:$section", span = { GridItemSpan(maxLineSpan) }, contentType = "row") {
                                val rowState = if (section == sections.first().first) topRowState else rememberLazyListState()
                                val movingIndex = tiles.indexOfFirst { it.key == moving?.key }
                                LaunchedEffect(movingIndex) {
                                    if (movingIndex >= 0 && rowState.layoutInfo.visibleItemsInfo.none { it.index == movingIndex }) {
                                        rowState.scrollToItem(movingIndex)
                                        focus(moving?.key)
                                    }
                                }
                                LazyRow(state = rowState, horizontalArrangement = Arrangement.spacedBy(Tokens.columnGap),
                                    contentPadding = PaddingValues(horizontal = rowInset, vertical = 6.dp)) {
                                    itemsIndexed(tiles, key = { _, tile -> tile.key }, contentType = { _, _ -> "tile" }) { index, tile ->
                                        Box(Modifier.width(rowTileWidth)) { renderTile(tile, index) }
                                    }
                                }
                            }
                        } else {
                            itemsIndexed(tiles, key = { _, tile -> tile.key }, contentType = { _, _ -> "tile" }) { index, tile ->
                                renderTile(tile, index)
                            }
                        }
                    }
                }
            }
        }

        menuTile?.let { tile ->
            val close = { menuTile = null; focus(tile.key) }
            val moveLabel = stringResource(R.string.menu_move)
            val hideLabel = stringResource(R.string.menu_hide)
            val infoLabel = stringResource(R.string.menu_app_info)
            val cancelLabel = stringResource(R.string.menu_cancel)
            val options = buildList {
                add(MenuOption(moveLabel) {
                    menuTile = null
                    val keys = catalog?.visible(tile.section).orEmpty().map { it.key }
                    moving = MoveState(tile.section, mutableStateListOf(*keys.toTypedArray()), keys, tile.key)
                    focus(tile.key)
                })
                if (tile.hideable) add(MenuOption(hideLabel) {
                    menuTile = null
                    val siblings = catalog?.visible(tile.section).orEmpty()
                    val i = siblings.indexOfFirst { it.key == tile.key }
                    val next = siblings.getOrNull(i + 1) ?: siblings.getOrNull(i - 1)
                    onHide(tile)
                    focus(next?.key)
                })
                if (tile.action is TileAction.App) {
                    val favoriteLabel = stringResource(if (tile.section == Section.FAVORITES) R.string.menu_unfavorite else R.string.menu_favorite)
                    add(MenuOption(favoriteLabel) { onFavorite(tile); backToTop() })
                    add(MenuOption(infoLabel) { close(); onAppInfo(tile) })
                }
                add(MenuOption(cancelLabel) { close() })
            }
            TileMenu(title = tile.title, options = options, onDismiss = { close() })
        }
    }
}

@Composable
private fun HomeBackHandler(enabled: Boolean, isHome: Boolean, away: () -> Boolean, onReturn: () -> Unit) {
    BackHandler(enabled = enabled && (isHome || away())) { if (away()) onReturn() }
}

private val confirmKeys = setOf(Key.DirectionCenter, Key.Enter, Key.NumPadEnter)

@Composable
private fun sectionTitle(section: Section): String = when (section) {
    Section.FAVORITES -> stringResource(R.string.section_favorites)
    Section.APPS -> stringResource(R.string.section_apps)
    Section.PROJECTOR -> stringResource(R.string.section_projector)
    Section.MORE -> stringResource(R.string.section_more)
}
