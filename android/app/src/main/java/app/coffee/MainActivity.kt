package app.coffee

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot

class MainActivity : ComponentActivity() {
    private val vm: AppState by viewModels()

    // The app reads and sends only while it is on screen; the background check covers the rest.
    override fun onStart() { super.onStart(); vm.setForeground(true) }
    override fun onStop() { super.onStop(); vm.setForeground(false) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppTheme(vm.theme) { p ->
                SideEffect {
                    val bars = WindowCompat.getInsetsController(window, window.decorView)
                    bars.isAppearanceLightStatusBars = !p.dark
                    bars.isAppearanceLightNavigationBars = !p.dark
                }
                Box(Modifier.fillMaxSize().background(p.bg)) {
                    if (vm.connected) Main(vm) else ConnectScreen(vm)
                }
            }
        }
    }
}

private class Tab(val title: String, val outline: ImageVector, val fill: ImageVector, val detail: ImageVector?, val detailOnFill: Boolean)

private val TABS = listOf(
    Tab("Find your next bag", Icons.NavBrowse, Icons.NavBrowseFill, null, false),
    Tab("Wish list", Icons.NavWish, Icons.NavWishFill, null, false),
    Tab("Activity", Icons.NavActivity, Icons.NavActivityFill, Icons.NavActivityHands, true),
    Tab("Atlas", Icons.NavFarms, Icons.NavFarmsFill, Icons.NavFarmsFolds, true),
    Tab("Backlog", Icons.NavBacklog, Icons.NavBacklogFill, Icons.NavBacklogLinks, false),
)
private val NAMES = listOf("Browse", "Wish list", "Activity", "Atlas", "Backlog")

/** Heartbeat for the link to the Mac: a pulsing green dot while it answers, red when it does not. */
@Composable
private fun MacDot(vm: AppState) {
    val p = LocalPalette.current
    val state = when { vm.offline -> "Mac out of reach"; vm.loaded -> "Connected to the Mac"; else -> "Connecting to the Mac" }
    Box(Modifier.padding(end = 6.dp).semantics { contentDescription = state }) {
        Pulse(if (vm.offline) p.no else if (vm.loaded) p.yes else p.muted, 8.dp, animate = vm.loaded && !vm.offline)
    }
}

@Composable
private fun Main(vm: AppState) {
    val p = LocalPalette.current
    var settings by remember { mutableStateOf(false) }
    var filters by remember { mutableStateOf(false) }
    var profiles by remember { mutableStateOf(false) }
    var session by remember { mutableIntStateOf(0) }
    val context = LocalContext.current
    var flights by remember { mutableStateOf(listOf<Pair<Int, Offset>>()) }
    var nextFlight by remember { mutableIntStateOf(0) }
    var wishAt by remember { mutableStateOf(Offset.Zero) }
    var landed by remember { mutableIntStateOf(0) }
    val bump = remember { Animatable(1f) }
    LaunchedEffect(landed) {
        if (landed > 0) { bump.snapTo(1f); bump.animateTo(1.4f, tween(110)); bump.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) }
    }
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (vm.notifications && !Checks.allowed(context)) askNotifications.launch(android.Manifest.permission.POST_NOTIFICATIONS)
    }
    BackHandler(settings) { settings = false }
    BackHandler(vm.tab != 0 && !settings) { vm.tab = 0 }
    val alert = vm.followedSources.any { it.late }

    CompositionLocalProvider(LocalFlight provides { from -> nextFlight++; flights = flights + (nextFlight to from) }, LocalShowOnMap provides vm::showOnMap) {
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            // Header: the title in Bricolage, the settings gear boxed like the Mac's.
            Column(Modifier.fillMaxWidth().background(p.panel)) {
                Row(Modifier.statusBarsPadding().height(60.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (settings) IconBtn(Icons.Back, "Back", { settings = false })
                    Heading(if (settings) "Settings" else TABS[vm.tab].title, Modifier.weight(1f).padding(start = if (settings) 4.dp else 0.dp), size = 23f)
                    MacDot(vm)
                    IconBtn(Icons.Gear, "Settings", { settings = !settings }, boxed = true, tint = if (settings) p.accent else p.muted, size = 40.dp, iconSize = 21.dp)
                }
                Hairline()
            }
            when (vm.updateState) {
                "downloading" -> Column(Modifier.fillMaxWidth()) {
                    Box(Modifier.fillMaxWidth(vm.updateProgress.coerceIn(0f, 1f)).height(2.dp).background(p.accent))
                }
                "ready" -> vm.updateFile?.let { file ->
                    Row(Modifier.fillMaxWidth().background(p.accent.copy(alpha = .08f)).padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Txt("Update ${vm.updateName} is ready", Modifier.weight(1f), size = 13.5f, weight = 600)
                        Btn("Install", { installApk(context, file) }, Modifier.height(34.dp), primary = true)
                    }
                }
            }
            if (vm.offline) Txt(
                when {
                    vm.pending > 0 -> "Mac out of reach: ${vm.pending} ${if (vm.pending == 1) "change" else "changes"} saved on this phone, sent when it wakes"
                    vm.loaded -> "Mac out of reach: showing the last copy"
                    else -> "Can't reach the Mac. Is it awake and on the same Wi-Fi?"
                },
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), size = 12.5f, color = p.muted,
            )
            vm.message?.let { Txt(it, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), size = 13f, weight = 600, color = p.no) }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    settings -> SettingsScreen(vm) { askNotifications.launch(android.Manifest.permission.POST_NOTIFICATIONS) }
                    vm.tab == 0 -> BrowseScreen(vm, { profiles = true }) { session++; filters = true }
                    vm.tab == 1 -> WishScreen(vm)
                    vm.tab == 2 -> ActivityScreen(vm)
                    vm.tab == 3 -> FarmsScreen(vm)
                    else -> BacklogScreen(vm)
                }
            }
            // Bottom navigation: icons only; the selected one is filled.
            Column(Modifier.fillMaxWidth().background(p.panel)) {
                Hairline()
                Row(Modifier.navigationBarsPadding().fillMaxWidth().height(58.dp)) {
                    TABS.forEachIndexed { i, t ->
                        val on = !settings && vm.tab == i
                        Box(Modifier.weight(1f).fillMaxSize().tap(true) { vm.tab = i; settings = false }, contentAlignment = Alignment.Center) {
                            Box(
                                Modifier.size(26.dp).then(
                                    if (i == 1) Modifier.onGloballyPositioned { wishAt = it.positionInRoot() + Offset(it.size.width / 2f, it.size.height / 2f) }
                                        .graphicsLayer { scaleX = bump.value; scaleY = bump.value } else Modifier,
                                ),
                            ) {
                                if (on) {
                                    Glyph(t.fill, p.accent, 26.dp)
                                    t.detail?.let { Glyph(it, if (t.detailOnFill) p.panel else p.accent, 26.dp) }
                                } else Glyph(t.outline, p.muted, 26.dp)
                            }
                            if (i == 2 && alert) Box(Modifier.align(Alignment.Center).padding(start = 22.dp, bottom = 22.dp).size(8.dp).background(p.warn, androidx.compose.foundation.shape.CircleShape))
                        }
                    }
                }
            }
        }
        BottomSheet(filters, { filters = false }) { FilterContent(vm, session) { filters = false } }
        BottomSheet(profiles, { profiles = false }) { ProfileSheet(vm) { profiles = false } }
        for ((id, from) in flights) key(id) { FlyingHeart(from, wishAt) { flights = flights.filter { it.first != id }; landed++ } }
    }
    }
}
