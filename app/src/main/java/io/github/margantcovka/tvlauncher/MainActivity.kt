package io.github.margantcovka.tvlauncher

import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import io.github.margantcovka.tvlauncher.ui.LocalProjectPalette
import io.github.margantcovka.tvlauncher.ui.palette
import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.os.UserManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import androidx.core.content.ContextCompat
import io.github.margantcovka.tvlauncher.data.Catalog
import io.github.margantcovka.tvlauncher.data.DeviceCapabilities
import io.github.margantcovka.tvlauncher.data.Appearance
import io.github.margantcovka.tvlauncher.data.ConnectivityState
import io.github.margantcovka.tvlauncher.data.Background
import io.github.margantcovka.tvlauncher.data.Wallpaper
import io.github.margantcovka.tvlauncher.data.Images
import io.github.margantcovka.tvlauncher.data.Launcher
import io.github.margantcovka.tvlauncher.data.LauncherRepository
import io.github.margantcovka.tvlauncher.data.LauncherTile
import io.github.margantcovka.tvlauncher.data.TileAction
import io.github.margantcovka.tvlauncher.data.TileSpec
import io.github.margantcovka.tvlauncher.data.Weather
import io.github.margantcovka.tvlauncher.data.WeatherSource
import io.github.margantcovka.tvlauncher.ui.CityScreen
import io.github.margantcovka.tvlauncher.ui.AppearanceScreen
import io.github.margantcovka.tvlauncher.ui.SystemSettings
import io.github.margantcovka.tvlauncher.ui.MaintenanceScreen
import io.github.margantcovka.tvlauncher.ui.ControlCenter
import io.github.margantcovka.tvlauncher.ui.bootExperience
import androidx.compose.ui.viewinterop.AndroidView
import io.github.margantcovka.tvlauncher.ui.HomeScreen
import io.github.margantcovka.tvlauncher.ui.SettingsScreen
import io.github.margantcovka.tvlauncher.ui.WeatherSettings
import io.github.margantcovka.tvlauncher.ui.Tokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {

    private enum class Screen { HOME, SYSTEM, APPEARANCE, SETTINGS, CITY, MAINTENANCE, CONTROL }
    private val hardware by lazy { DeviceCapabilities(this) }

    private lateinit var spec: TileSpec
    private lateinit var repository: LauncherRepository
    private lateinit var launcher: Launcher
    private var catalog by mutableStateOf<Catalog?>(null)
    private var screen by mutableStateOf(Screen.HOME)
    private var manageOrigin = Screen.APPEARANCE
    private var homePresses by mutableIntStateOf(0)
    private var isHome by mutableStateOf(false)
    private lateinit var weatherSource: WeatherSource
    private var weather by mutableStateOf<Weather?>(null)
    private var weatherSettings by mutableStateOf(WeatherSettings(enabled = true, fahrenheit = false, city = null, ipCity = null))
    private var weatherJob: Job? = null
    private var loadJob: Job? = null
    private var waitingForUnlock = false
    private val unlockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (getSystemService(UserManager::class.java).isUserUnlocked) recreate()
        }
    }
    private lateinit var wallpaperStore: Wallpaper
    private var wallpaper by mutableStateOf<ImageBitmap?>(null)
    private var background by mutableStateOf(Background.DYNAMIC)
    private var appearance by mutableStateOf(Appearance())
    private var wifiConnected by mutableStateOf(false)
    private var bluetoothState by mutableStateOf<ConnectivityState?>(null)
    private fun bluetoothLabel() = when (bluetoothState?.name) {
        "ON" -> "Ligado"
        "OFF" -> "Desligado"
        else -> "Estado indisponível"
    }
    private var canReadBluetooth by mutableStateOf(false)
    private val network by lazy { getSystemService(ConnectivityManager::class.java) }
    private val bluetooth by lazy { getSystemService(BluetoothManager::class.java)?.adapter }
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) = runOnUiThread(::refreshConnectivity)
        override fun onLost(network: Network) = runOnUiThread(::refreshConnectivity)
    }
    private val bluetoothReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = refreshConnectivity()
    }
    private val bluetoothPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        refreshConnectivity()
    }
    private val pickWallpaper = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val uri = result.data?.data?.takeIf { result.resultCode == RESULT_OK && it.scheme == "content" }
        if (uri != null) lifecycleScope.launch {
            val image = withContext(Dispatchers.IO) {
                runCatching { wallpaperStore.saveFrom(uri).asImageBitmap() }.getOrNull()
            }
            if (image == null) toast(getString(R.string.toast_wallpaper_failed))
            else {
                wallpaper = image
                selectBackground(Background.CUSTOM)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val user = getSystemService(UserManager::class.java)
        if (!user.isUserUnlocked) {
            setContentView(bootExperience(this))
            waitingForUnlock = true
            ContextCompat.registerReceiver(
                this, unlockReceiver, IntentFilter(Intent.ACTION_USER_UNLOCKED), ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            // Avoid credential-encrypted preferences and cached images until Android unlocks them.
            if (user.isUserUnlocked) recreate()
            return
        }
        Debug.flags = intent?.getIntExtra("dbg", 0) ?: 0
        spec = tileSpec()
        repository = LauncherRepository(applicationContext, spec)
        launcher = Launcher(this)
        wallpaperStore = Wallpaper(this)
        background = repository.prefs.background
        appearance = repository.prefs.appearance
        lifecycleScope.launch {
            wallpaper = withContext(Dispatchers.IO) { wallpaperStore.load()?.asImageBitmap() }
        }
        weatherSource = WeatherSource(applicationContext)
        weatherSettings = weatherSettings()
        weather = weatherSource.cached()
        isHome = intent?.hasCategory(Intent.CATEGORY_HOME) == true
        setContent {
            CompositionLocalProvider(LocalProjectPalette provides appearance.theme.palette) {
                LauncherContent()
            }
        }
        // Экран целиком закрывает непрозрачный фон полки: фон окна — лишняя заливка на каждом кадре.
        window.setBackgroundDrawable(null)
    }

    @Composable
    private fun LauncherContent() {
        val current = catalog
        val settingsState = rememberSaveableStateHolder()
        if (current == null && screen == Screen.HOME) {
            AndroidView(factory = ::bootExperience, modifier = androidx.compose.ui.Modifier.fillMaxSize())
        } else if (screen == Screen.CITY) {
            CityScreen(
                automaticLabel = weatherSettings.ipCity,
                search = { query -> withContext(Dispatchers.IO) { runCatching { weatherSource.search(query) }.getOrNull() } },
                onPick = { place -> weatherSource.manualPlace = place; weatherChanged(); screen = Screen.SETTINGS },
                onBack = { screen = Screen.SETTINGS },
            )
        } else if (screen == Screen.SYSTEM) {
            androidx.activity.compose.BackHandler { screen = Screen.HOME }
            settingsState.SaveableStateProvider("system") {
                SystemSettings(
                    hardware, current?.all.orEmpty(), wifiConnected,
                    bluetoothLabel(),
                    openNative = { launcher.open(TileAction.Native(it)) },
                    openTile = ::open,
                    manageApps = { manageOrigin = Screen.SYSTEM; screen = Screen.SETTINGS },
                    appearance = { screen = Screen.APPEARANCE },
                    maintenance = { screen = Screen.MAINTENANCE },
                    performance = appearance.performance.label,
                    cyclePerformance = ::cyclePerformance,
                )
            }
        } else if (screen == Screen.MAINTENANCE) {
            androidx.activity.compose.BackHandler { screen = Screen.SYSTEM }
            val panels = androidx.compose.runtime.remember { hardware.available() }
            settingsState.SaveableStateProvider("maintenance") {
                MaintenanceScreen(
                    onStorage = panels[DeviceCapabilities.Panel.STORAGE]?.let { endpoint -> { launcher.open(TileAction.Native(endpoint)) } },
                    onNetwork = panels[DeviceCapabilities.Panel.NETWORK]?.let { endpoint -> { launcher.open(TileAction.Native(endpoint)) } },
                    onApps = { manageOrigin = Screen.MAINTENANCE; screen = Screen.SETTINGS },
                    onResetAppearance = {
                        appearance = Appearance()
                        repository.prefs.appearance = appearance
                        selectBackground(Background.DYNAMIC)
                    },
                )
            }
        } else if (screen == Screen.APPEARANCE) {
            androidx.activity.compose.BackHandler { screen = Screen.SYSTEM }
            settingsState.SaveableStateProvider("appearance") {
                AppearanceScreen(
                    appearance, background, wallpaper != null, weatherSettings.enabled,
                    onAppearance = { value ->
                        repository.prefs.appearance = value
                        appearance = value
                    },
                    onBackground = ::selectBackground,
                    onWallpaper = ::chooseWallpaper,
                    onToggleWeather = { weatherSource.enabled = !weatherSource.enabled; weatherChanged() },
                    onSettings = { manageOrigin = Screen.APPEARANCE; screen = Screen.SETTINGS },
                )
            }
        } else if (screen == Screen.SETTINGS && current != null) {
            settingsState.SaveableStateProvider("management") {
                SettingsScreen(
                    catalog = current,
                    onToggleHidden = { tile -> repository.prefs.setHidden(tile.key, tile.key !in current.hidden); rearrange() },
                    onResetOrder = { repository.prefs.resetOrder(); rearrange(); toast(getString(R.string.toast_order_reset)) },
                    weather = weatherSettings,
                    onToggleWeather = { weatherSource.enabled = !weatherSource.enabled; weatherChanged() },
                    onToggleUnits = { weatherSource.fahrenheit = !weatherSource.fahrenheit; weatherChanged() },
                    onChooseCity = { screen = Screen.CITY },
                    onBluetoothStatus = if (Build.VERSION.SDK_INT >= 31 && bluetooth != null && !canReadBluetooth) {
                        { bluetoothPermission.launch(Manifest.permission.BLUETOOTH_CONNECT) }
                    } else null,
                    onBack = { screen = manageOrigin },
                )
            }
        } else {
            Box {
                HomeScreen(
                    catalog = current,
                    spec = spec,
                    isHome = isHome,
                    controlOpen = screen == Screen.CONTROL,
                    homePresses = homePresses,
                    weather = weather,
                    background = background,
                    wallpaper = wallpaper,
                    appearance = appearance,
                    wifiConnected = wifiConnected,
                    bluetoothState = bluetoothState,
                    onAppearance = { screen = Screen.SYSTEM },
                    onControlCenter = { screen = Screen.CONTROL },
                    onOpen = ::open,
                    onAppInfo = { tile -> (tile.action as? TileAction.App)?.let(launcher::appInfo) },
                    onHide = { tile -> repository.prefs.setHidden(tile.key, true); rearrange() },
                    onFavorite = { tile -> repository.prefs.toggleFavorite(tile.key); rearrange() },
                    onReorder = { section, keys -> current?.let { repository.prefs.setOrder(it.orderWith(section, keys)) }; rearrange() },
                )
                if (screen == Screen.CONTROL) {
                    ControlCenter(
                        hardware, current?.all.orEmpty(), wifiConnected, bluetoothLabel(), appearance.theme,
                        openNative = { launcher.open(TileAction.Native(it)) },
                        openTile = ::open,
                        openSettings = { screen = Screen.SYSTEM },
                        openAppearance = { screen = Screen.APPEARANCE },
                        performance = appearance.performance.label,
                        cyclePerformance = ::cyclePerformance,
                        onDismiss = { screen = Screen.HOME },
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (waitingForUnlock) return
        refreshConnectivity()
        if (catalog != null) startWeather()
        // Перечитываем список при каждом возвращении: могли поставить или удалить приложение,
        // подключить HDMI. Неизменившиеся плитки берутся из кэша, и если ничего не поменялось, экран не трогаем.
        if (loadJob?.isActive != true) loadJob = lifecycleScope.launch {
            val initialLoad = catalog == null
            val fresh = withContext(Dispatchers.Default) { repository.load() }
            if (!fresh.sameAs(catalog)) catalog = repository.arrange()
            if (initialLoad && lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) {
                startWeather()
            }
        }
    }

    @Suppress("DEPRECATION")
    override fun onStart() {
        super.onStart()
        if (waitingForUnlock) return
        network?.registerDefaultNetworkCallback(networkCallback)
        val filter = IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED)
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(bluetoothReceiver, filter, RECEIVER_EXPORTED)
        else registerReceiver(bluetoothReceiver, filter)
    }

    override fun onStop() {
        if (!waitingForUnlock) {
            network?.unregisterNetworkCallback(networkCallback)
            unregisterReceiver(bluetoothReceiver)
        }
        super.onStop()
    }

    override fun onDestroy() {
        if (waitingForUnlock) unregisterReceiver(unlockReceiver)
        super.onDestroy()
    }

    private fun refreshConnectivity() {
        wifiConnected = network?.getNetworkCapabilities(network?.activeNetwork)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        canReadBluetooth = Build.VERSION.SDK_INT < 31 ||
            checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        bluetoothState = when {
            bluetooth == null -> null
            !canReadBluetooth -> ConnectivityState.UNKNOWN
            runCatching { bluetooth?.isEnabled }.getOrNull() == true -> ConnectivityState.ON
            else -> ConnectivityState.OFF
        }
    }

    private fun selectBackground(value: Background) {
        repository.prefs.background = value
        background = value
    }

    private fun cyclePerformance() {
        appearance = appearance.copy(performance = appearance.performance.next())
        repository.prefs.appearance = appearance
    }

    private fun wallpaperPicker(): Intent {
        val picker = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*")
        if (picker.resolveActivity(packageManager)?.packageName != "com.android.tv.frameworkpackagestubs") return picker
        return Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*")
            .setComponent(ComponentName("com.android.gallery3d", "com.android.gallery3d.app.GalleryActivity"))
    }

    private fun chooseWallpaper() {
        try {
            pickWallpaper.launch(wallpaperPicker())
        } catch (_: android.content.ActivityNotFoundException) {
            toast(getString(R.string.toast_wallpaper_failed))
        }
    }

    override fun onPause() {
        super.onPause()
        weatherJob?.cancel()
    }

    private companion object {
        /** Паузы перед повтором после сбоя: короткий сбой сервиса почти незаметен, долгий не долбит сеть. */
        val RETRY_MS = longArrayOf(15_000, 30_000, 60_000, 120_000)
    }

    /** Погода обновляется, пока лаунчер на экране: сразу, если устарела, потом раз в полчаса. */
    private fun startWeather() {
        weatherJob?.cancel()
        if (!weatherSource.enabled) return
        weatherJob = lifecycleScope.launch {
            var failures = 0
            while (true) {
                if (weatherSource.isStale() || weather == null) {
                    val fresh = withContext(Dispatchers.IO) { weatherSource.fetch() }
                    if (fresh != null) weather = fresh
                    failures = if (fresh != null) 0 else failures + 1
                }
                weatherSettings = weatherSettings()
                delay(if (failures > 0) RETRY_MS[minOf(failures, RETRY_MS.size) - 1] else WeatherSource.MAX_AGE_MS)
            }
        }
    }

    private fun weatherChanged() {
        weatherSettings = weatherSettings()
        weather = weatherSource.cached()
        startWeather()
    }

    private fun weatherSettings() = WeatherSettings(
        enabled = weatherSource.enabled,
        fahrenheit = weatherSource.fahrenheit,
        city = weatherSource.manualPlace?.city,
        ipCity = weatherSource.ipCity(),
    )

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // On this projector, JmLauncher dispatches Home as a bare explicit intent.
        val vendorHome = intent.action == null && intent.component?.className == javaClass.name
        if (!packageName.endsWith(".cinema") && (intent.hasCategory(Intent.CATEGORY_HOME) || vendorHome)) {
            isHome = true
            if (screen != Screen.HOME) screen = Screen.HOME else homePresses++
        }
    }

    private fun open(tile: LauncherTile) {
        if (tile.action == TileAction.LauncherSettings) {
            screen = Screen.SYSTEM
        } else if (!launcher.open(tile.action)) {
            toast(getString(R.string.toast_open_failed, tile.title))
        }
    }

    private fun rearrange() {
        catalog = repository.arrange()
    }

    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()

    private fun Catalog.sameAs(other: Catalog?): Boolean =
        other != null && hidden == other.hidden && all.size == other.all.size && all.indices.all { all[it] == other.all[it] }

    /** Размер плитки в пикселях при фокусном масштабе — под него готовятся картинки. */
    private fun tileSpec(): TileSpec {
        val dm = resources.displayMetrics
        val d = dm.density
        val screenDp = dm.widthPixels / d
        val tileDp = (screenDp - 2 * Tokens.sidePadding.value - (Tokens.columns - 1) * Tokens.columnGap.value) / Tokens.columns
        val w = (tileDp * d * Tokens.focusedScale).roundToInt()
        val h = (w * 9f / 16f).roundToInt()
        return Images.tileSpec(w, h, Tokens.tileCorner.value * d * Tokens.focusedScale, Tokens.tileShadowBlur.value * d)
    }
}
