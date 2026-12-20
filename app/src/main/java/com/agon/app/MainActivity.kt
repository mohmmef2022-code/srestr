package com.agon.app

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.agon.app.data.Kind
import com.agon.app.data.Track
import com.agon.app.playback.AudioService
import com.agon.app.ui.components.*
import com.agon.app.ui.screens.*
import com.agon.app.ui.theme.AgonAppTheme
import com.agon.app.viewmodel.MawjModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.Locale

fun Context.inArabic(): Context {
    val locale = Locale.forLanguageTag("ar")
    val config = Configuration(resources.configuration).apply {
        setLocale(locale)
        setLayoutDirection(locale)
    }
    return createConfigurationContext(config)
}

class MainActivity : ComponentActivity() {
    private val model by viewModels<MawjModel>()
    private var fromControls by mutableStateOf(false)

    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(newBase.inArabic())

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) fromControls = intent.action == AudioService.SHOW_PLAYER
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AgonAppTheme(darkTheme = !model.user.lightMode) {
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        when {
                            model.loading -> Box(contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                            model.loadFailed -> EmptyBlock(Icons.Rounded.ErrorOutline, "تعذّر فتح المكتبة", "حاول قراءة الملفات المحفوظة مرة أخرى.", "إعادة المحاولة", model::load)
                            else -> MainApp(model, fromControls) { fromControls = false }
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        model.foreground(true)
    }

    override fun onStop() {
        model.foreground(false)
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == AudioService.SHOW_PLAYER) fromControls = true
    }
}

const val WATCH = "watch/{id}"
const val FEED = "reels/{id}"
const val LISTEN = "listen"
const val GALLERY = "gallery"

enum class Tab(val path: String, val title: String, val symbol: Mark) {
    HOME("home", "الرئيسية", Mark.Home),
    VIDEOS("videos", "الفيديوهات", Mark.Video),
    REELS(FEED, "ريلز", Mark.Reel),
    MUSIC("audio", "الصوتيات", Mark.Music),
    LIBRARY("library", "مكتبتي", Mark.Library)
}

@Stable
class AppRouter(val nav: NavHostController, val model: MawjModel) {
    var adding by mutableStateOf(false)
    var options by mutableStateOf<Track?>(null)
    var removing by mutableStateOf<Track?>(null)
    var scrollRequest by mutableIntStateOf(0)
    var showImports by mutableIntStateOf(0)
    private val here get() = nav.currentDestination?.route

    fun back() {
        if (here == FEED || here == WATCH) model.closeVideo()
        nav.popBackStack()
    }

    fun to(path: String) {
        if (here == FEED || here == WATCH) model.closeVideo()
        nav.navigate(path) { launchSingleTop = true }
    }

    fun tab(tab: Tab) {
        if (here == tab.path) {
            if (tab == Tab.REELS) to(GALLERY) else scrollRequest++
            return
        }
        if (here == FEED || here == WATCH) model.closeVideo()
        if (tab == Tab.HOME) {
            nav.popBackStack(Tab.HOME.path, false)
            return
        }
        val route = if (tab == Tab.REELS) model.reels.firstOrNull()?.let { "reels/${it.id}" } ?: GALLERY else tab.path
        nav.navigate(route) {
            popUpTo(Tab.HOME.path) { inclusive = false }
            launchSingleTop = true
        }
    }

    fun play(item: Track, queue: List<Track> = model.songs, shuffle: Boolean = false) {
        options = null
        when (item.kind) {
            Kind.Audio -> {
                model.playSong(item, queue, shuffle)
                if (here != LISTEN) to(LISTEN)
            }
            Kind.Video -> {
                val replace = here == WATCH
                if (here == FEED || replace) model.closeVideo()
                nav.navigate("watch/${item.id}") {
                    if (replace) popUpTo(WATCH) { inclusive = true }
                    launchSingleTop = true
                }
            }
            Kind.Reel -> {
                val replace = here == FEED
                if (here == WATCH || replace) model.closeVideo()
                nav.navigate("reels/${item.id}") {
                    if (replace) popUpTo(FEED) { inclusive = true }
                    launchSingleTop = true
                }
            }
        }
    }
}

val LocalApp = staticCompositionLocalOf<AppRouter> { error("Navigation is not initialized") }

@Composable
private fun MainApp(model: MawjModel, fromControls: Boolean, handled: () -> Unit) {
    val controller = rememberNavController()
    val app = remember(controller, model) { AppRouter(controller, model) }
    val entry by controller.currentBackStackEntryAsState()
    val current = entry?.destination?.route ?: Tab.HOME.path
    val selected = if (current == GALLERY) Tab.REELS else Tab.entries.find { it.path == current }
    val snackbar = remember { SnackbarHostState() }
    val owner = LocalLifecycleOwner.current
    val activity = androidx.activity.compose.LocalActivity.current
    val light = model.user.lightMode
    SideEffect {
        activity?.window?.let { window ->
            val bars = WindowCompat.getInsetsController(window, window.decorView)
            bars.isAppearanceLightStatusBars = light && current !in listOf(FEED, WATCH, LISTEN)
            bars.isAppearanceLightNavigationBars = light && current != LISTEN
        }
    }
    val advancing = model.audio.playing || model.video.playing
    LaunchedEffect(owner, model, advancing) {
        if (advancing) owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (isActive) {
                model.tick()
                delay(220)
            }
        }
    }
    LaunchedEffect(model) {
        for (message in model.messages) {
            snackbar.showSnackbar(message, duration = SnackbarDuration.Short)
        }
    }
    LaunchedEffect(model, app) {
        for (added in model.additions) {
            if (added.size == 1) app.play(added.first()) else {
                app.showImports++
                app.tab(Tab.LIBRARY)
            }
        }
    }
    LaunchedEffect(fromControls, model.audio.id) {
        if (fromControls && model.audio.id != null) {
            if (current != LISTEN) app.to(LISTEN)
            handled()
        }
    }
    CompositionLocalProvider(LocalApp provides app) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                if (selected != null) {
                    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow).navigationBarsPadding()) {
                        if (current != FEED) MiniPlayer()
                        MainNavigation(selected)
                    }
                }
            }
        ) { padding ->
            NavHost(
                navController = controller,
                startDestination = Tab.HOME.path,
                modifier = Modifier.fillMaxSize().padding(bottom = padding.calculateBottomPadding()),
                enterTransition = { fadeIn(tween(145)) }, exitTransition = { fadeOut(tween(90)) },
                popEnterTransition = { fadeIn(tween(145)) }, popExitTransition = { fadeOut(tween(80)) }
            ) {
                composable(Tab.HOME.path) { SafePage { HomeScreen() } }
                composable(Tab.VIDEOS.path) { SafePage { VideosScreen() } }
                composable(Tab.MUSIC.path) { SafePage { AudioScreen() } }
                composable(Tab.LIBRARY.path) { SafePage { LibraryScreen() } }
                composable(GALLERY) { SafePage { ReelsGallery() } }
                composable("search") { SafePage(true) { SearchScreen() } }
                composable("settings") { SafePage(true) { SettingsScreen() } }
                composable(WATCH) { dest ->
                    val item = model.find(dest.arguments?.getString("id"))
                    if (item != null) WatchScreen(item) else MissingTrack()
                }
                composable(FEED) { dest -> ReelsScreen(dest.arguments?.getString("id")) }
                composable(LISTEN) { MusicPlayer() }
            }
        }
        AppSheets()
    }
}

@Composable
private fun SafePage(bottom: Boolean = false, content: @Composable () -> Unit) {
    Box(
        Modifier.fillMaxSize().statusBarsPadding()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .then(if (bottom) Modifier.navigationBarsPadding().imePadding() else Modifier),
        contentAlignment = Alignment.TopCenter
    ) { Box(Modifier.widthIn(max = 690.dp).fillMaxSize()) { content() } }
}

@Composable
fun MissingTrack() {
    val app = LocalApp.current
    EmptyBlock(Icons.Rounded.ErrorOutline, "الملف غير متاح", "قد يكون الملف قد نُقل أو حُذف من الجهاز.", "رجوع", app::back)
}
