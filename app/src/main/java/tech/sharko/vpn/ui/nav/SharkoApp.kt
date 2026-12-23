package tech.sharko.vpn.ui.nav

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Tune
import androidx.navigation.navArgument
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.flow.map
import tech.sharko.vpn.Graph
import tech.sharko.vpn.data.prefs.DeviceHwid
import tech.sharko.vpn.ui.components.LocalHazeState
import tech.sharko.vpn.ui.components.hazeBackdrop
import tech.sharko.vpn.ui.matrix.MatrixBackground
import tech.sharko.vpn.ui.matrix.MatrixBurst
import tech.sharko.vpn.ui.matrix.matrixTapBursts
import tech.sharko.vpn.ui.matrix.rememberMatrixTapVibrator
import tech.sharko.vpn.R
import tech.sharko.vpn.ui.components.BottomGridBar
import tech.sharko.vpn.ui.components.SharkoBackButton
import tech.sharko.vpn.ui.components.NavCell
import tech.sharko.vpn.ui.home.HomeRoute
import tech.sharko.vpn.ui.log.LogRoute
import tech.sharko.vpn.ui.servers.ServersRoute
import tech.sharko.vpn.ui.settings.SettingsRoute
import tech.sharko.vpn.ui.settings.SettingsPages
import tech.sharko.vpn.ui.theme.SharkoTheme

object NavMotion {
    const val PAGE_MILLIS = 560
    const val DEPTH_SCALE = 0.94f
    const val DEPTH_ALPHA = 0.5f
    const val ENTER_MILLIS = 320
    const val EXIT_MILLIS = 280
    const val FADE_IN_MILLIS = 240
    const val FADE_OUT_MILLIS = 200
    const val ENTER_SLIDE_DIVISOR = 6
    const val EXIT_SLIDE_DIVISOR = 8
}

private val PageEasing = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

private fun depthOut(): ExitTransition =
    scaleOut(
        animationSpec = tween(NavMotion.PAGE_MILLIS, easing = PageEasing),
        targetScale = NavMotion.DEPTH_SCALE
    ) + fadeOut(
        animationSpec = tween(NavMotion.PAGE_MILLIS, easing = PageEasing),
        targetAlpha = NavMotion.DEPTH_ALPHA
    )

private fun depthIn(): EnterTransition =
    scaleIn(
        animationSpec = tween(NavMotion.PAGE_MILLIS, easing = PageEasing),
        initialScale = NavMotion.DEPTH_SCALE
    ) + fadeIn(
        animationSpec = tween(NavMotion.PAGE_MILLIS, easing = PageEasing),
        initialAlpha = NavMotion.DEPTH_ALPHA
    )

object Routes {
    const val HOME = "home"
    const val SERVERS = "servers?import={import}"
    const val LOG = "log"
    const val SETTINGS = "settings"
    const val SETTINGS_PAGE = "settings/{page}"
}

private fun Modifier.sharkoSwipeFlip(
    progress: androidx.compose.runtime.MutableFloatState,
    scope: CoroutineScope,
    backEnabled: Boolean,
    onSwipeLeft: () -> Unit,
    onBackCommit: () -> Unit
): Modifier = pointerInput(backEnabled) {
    var totalDrag = 0f
    var active = false
    var transformed = false
    var animating = false
    detectHorizontalDragGestures(
        onDragStart = {
            totalDrag = 0f
            transformed = false
            active = !animating
        },
        onDragEnd = {
            if (!active) return@detectHorizontalDragGestures
            active = false
            val threshold = size.width / 5f
            when {
                totalDrag >= threshold && backEnabled -> {
                    animating = true
                    scope.launch {
                        launch {
                            animate(
                                initialValue = progress.floatValue,
                                targetValue = 0f,
                                animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                            ) { value, _ -> progress.floatValue = value }
                            animating = false
                        }
                        onBackCommit()
                    }
                }
                totalDrag <= -threshold -> onSwipeLeft()
                transformed -> {
                    animating = true
                    scope.launch {
                        animate(
                            initialValue = progress.floatValue,
                            targetValue = 0f,
                            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                        ) { value, _ -> progress.floatValue = value }
                        animating = false
                    }
                }
            }
        },
        onDragCancel = {
            if (!active) return@detectHorizontalDragGestures
            active = false
            if (transformed) {
                animating = true
                scope.launch {
                    animate(
                        initialValue = progress.floatValue,
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                    ) { value, _ -> progress.floatValue = value }
                    animating = false
                }
            }
        }
    ) { change, dragAmount ->
        if (!active || animating) return@detectHorizontalDragGestures
        totalDrag += dragAmount
        if (totalDrag > 0f && backEnabled) {
            change.consume()
            transformed = true
            progress.floatValue = (totalDrag / (size.width / 5f)).coerceIn(0f, 1f)
        }
    }
}

@Composable
fun SharkoApp(
    onConnectRequested: () -> Unit,
    onDisconnectRequested: () -> Unit,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val selectedTab = if (currentRoute?.startsWith("settings") == true) {
        Routes.SETTINGS
    } else {
        Routes.HOME
    }
    val cells = listOf(
        NavCell(Routes.HOME, "01", stringResource(R.string.nav_connection), Icons.Rounded.PowerSettingsNew),
        NavCell(Routes.SETTINGS, "02", stringResource(R.string.nav_settings), Icons.Rounded.Tune)
    )
    val backDescription = stringResource(R.string.nav_back)
    val showBack = currentRoute != null &&
        currentRoute != Routes.HOME &&
        currentRoute != Routes.SETTINGS
    val swipeFraction = remember { mutableFloatStateOf(0f) }
    val swipeScope = rememberCoroutineScope()
    val appContext = LocalContext.current
    val hwidSeed = remember(appContext) { DeviceHwid.of(appContext).hashCode() }
    val matrixEnabled by Graph.settings.settings
        .map { it.matrixBackground }
        .collectAsStateWithLifecycle(initialValue = true)
    val botWords by Graph.subscriptionRepository.subscription
        .map { it?.botWords ?: emptyList() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val hazeState = remember { HazeState() }
    val bursts = remember { mutableStateListOf<MatrixBurst>() }
    val tapVibrator = rememberMatrixTapVibrator()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SharkoTheme.colors.canvas)
            .matrixTapBursts(matrixEnabled, bursts, tapVibrator)
    ) {
        if (matrixEnabled) {
            MatrixBackground(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeBackdrop(hazeState),
                bursts = bursts,
                seed = hwidSeed,
                botWords = botWords
            )
        }
        CompositionLocalProvider(LocalHazeState provides hazeState.takeIf { matrixEnabled }) {
    Column(
        modifier = Modifier
            .fillMaxSize()
    ) {
        if (showBack) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
            ) {
                SharkoBackButton(
                    label = backDescription,
                    contentDescription = backDescription,
                    onClick = { navController.popBackStack() }
                )
            }
        }
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier
                .weight(1f)
                .graphicsLayer {
                    val f = swipeFraction.floatValue
                    if (f > 0.001f) {
                        val s = 1f - 0.06f * f
                        scaleX = s
                        scaleY = s
                        alpha = 1f - 0.5f * f
                    }
                }
                .sharkoSwipeFlip(
                    progress = swipeFraction,
                    scope = swipeScope,
                    backEnabled = currentRoute != null && currentRoute != Routes.HOME,
                    onSwipeLeft = {
                        val route = navController.currentBackStackEntry?.destination?.route
                        val target = when (route) {
                            Routes.HOME -> Routes.SETTINGS
                            Routes.SETTINGS -> Routes.HOME
                            else -> null
                        }
                        if (target != null) {
                            navController.navigate(target) {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                            }
                        }
                    },
                    onBackCommit = { navController.popBackStack() }
                ),
            enterTransition = {
                slideInHorizontally(
                    animationSpec = tween(NavMotion.ENTER_MILLIS, easing = FastOutSlowInEasing),
                    initialOffsetX = { width -> width / NavMotion.ENTER_SLIDE_DIVISOR }
                ) + fadeIn(tween(NavMotion.FADE_IN_MILLIS))
            },
            exitTransition = {
                slideOutHorizontally(
                    animationSpec = tween(NavMotion.EXIT_MILLIS, easing = FastOutSlowInEasing),
                    targetOffsetX = { width -> -width / NavMotion.EXIT_SLIDE_DIVISOR }
                ) + fadeOut(tween(NavMotion.FADE_OUT_MILLIS))
            },
            popEnterTransition = {
                slideInHorizontally(
                    animationSpec = tween(NavMotion.ENTER_MILLIS, easing = FastOutSlowInEasing),
                    initialOffsetX = { width -> -width / NavMotion.ENTER_SLIDE_DIVISOR }
                ) + fadeIn(tween(NavMotion.FADE_IN_MILLIS))
            },
            popExitTransition = {
                slideOutHorizontally(
                    animationSpec = tween(NavMotion.EXIT_MILLIS, easing = FastOutSlowInEasing),
                    targetOffsetX = { width -> width / NavMotion.EXIT_SLIDE_DIVISOR }
                ) + fadeOut(tween(NavMotion.FADE_OUT_MILLIS))
            }
        ) {
            composable(
                route = Routes.HOME,
                exitTransition = {
                    if (targetState.destination.route == Routes.SETTINGS) {
                        depthOut()
                    } else {
                        slideOutHorizontally(
                            animationSpec = tween(NavMotion.EXIT_MILLIS, easing = FastOutSlowInEasing),
                            targetOffsetX = { width -> -width / NavMotion.EXIT_SLIDE_DIVISOR }
                        ) + fadeOut(tween(NavMotion.FADE_OUT_MILLIS))
                    }
                },
                popEnterTransition = {
                    if (initialState.destination.route == Routes.SETTINGS) {
                        depthIn()
                    } else {
                        slideInHorizontally(
                            animationSpec = tween(NavMotion.ENTER_MILLIS, easing = FastOutSlowInEasing),
                            initialOffsetX = { width -> -width / NavMotion.ENTER_SLIDE_DIVISOR }
                        ) + fadeIn(tween(NavMotion.FADE_IN_MILLIS))
                    }
                }
            ) {
                HomeRoute(
                    onConnect = onConnectRequested,
                    onDisconnect = onDisconnectRequested,
                    onOpenServers = { navController.navigate("servers") },
                    onImportClipboard = { navController.navigate("servers?import=clipboard") },
                    onImportManual = { navController.navigate("servers?import=manual") },
                    onImportQr = { navController.navigate("servers?import=qr") },
                    onOpenLog = { navController.navigate(Routes.LOG) }
                )
            }
            composable(
                route = Routes.SERVERS,
                arguments = listOf(
                    navArgument("import") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                ),
                enterTransition = {
                    if (initialState.destination.route?.startsWith("settings") == true) {
                        slideInHorizontally(
                            animationSpec = tween(NavMotion.PAGE_MILLIS, easing = FastOutSlowInEasing),
                            initialOffsetX = { width -> width }
                        )
                    } else {
                        slideInHorizontally(
                            animationSpec = tween(NavMotion.ENTER_MILLIS, easing = FastOutSlowInEasing),
                            initialOffsetX = { width -> width / NavMotion.ENTER_SLIDE_DIVISOR }
                        ) + fadeIn(tween(NavMotion.FADE_IN_MILLIS))
                    }
                },
                popExitTransition = {
                    if (targetState.destination.route?.startsWith("settings") == true) {
                        slideOutHorizontally(
                            animationSpec = tween(NavMotion.PAGE_MILLIS, easing = FastOutSlowInEasing),
                            targetOffsetX = { width -> width }
                        )
                    } else {
                        slideOutHorizontally(
                            animationSpec = tween(NavMotion.EXIT_MILLIS, easing = FastOutSlowInEasing),
                            targetOffsetX = { width -> width / NavMotion.EXIT_SLIDE_DIVISOR }
                        ) + fadeOut(tween(NavMotion.FADE_OUT_MILLIS))
                    }
                }
            ) { entry ->
                ServersRoute(initialAction = entry.arguments?.getString("import"))
            }
            composable(
                route = Routes.LOG,
                enterTransition = {
                    if (initialState.destination.route?.startsWith("settings") == true) {
                        slideInHorizontally(
                            animationSpec = tween(NavMotion.PAGE_MILLIS, easing = FastOutSlowInEasing),
                            initialOffsetX = { width -> width }
                        )
                    } else {
                        slideInHorizontally(
                            animationSpec = tween(NavMotion.ENTER_MILLIS, easing = FastOutSlowInEasing),
                            initialOffsetX = { width -> width / NavMotion.ENTER_SLIDE_DIVISOR }
                        ) + fadeIn(tween(NavMotion.FADE_IN_MILLIS))
                    }
                },
                popExitTransition = {
                    if (targetState.destination.route?.startsWith("settings") == true) {
                        slideOutHorizontally(
                            animationSpec = tween(NavMotion.PAGE_MILLIS, easing = FastOutSlowInEasing),
                            targetOffsetX = { width -> width }
                        )
                    } else {
                        slideOutHorizontally(
                            animationSpec = tween(NavMotion.EXIT_MILLIS, easing = FastOutSlowInEasing),
                            targetOffsetX = { width -> width / NavMotion.EXIT_SLIDE_DIVISOR }
                        ) + fadeOut(tween(NavMotion.FADE_OUT_MILLIS))
                    }
                }
            ) { LogRoute() }
            composable(
                route = Routes.SETTINGS,
                enterTransition = {
                    slideInHorizontally(
                        animationSpec = tween(NavMotion.PAGE_MILLIS, easing = PageEasing),
                        initialOffsetX = { width -> width }
                    )
                },
                exitTransition = { depthOut() },
                popEnterTransition = { depthIn() },
                popExitTransition = {
                    slideOutHorizontally(
                        animationSpec = tween(NavMotion.PAGE_MILLIS, easing = PageEasing),
                        targetOffsetX = { width -> width }
                    )
                }
            ) {
                SettingsRoute(
                    onOpenPage = { page ->
                        when (page) {
                            SettingsPages.URL_SCHEMES -> navController.navigate("servers")
                            "log" -> navController.navigate(Routes.LOG)
                            else -> navController.navigate("settings/$page")
                        }
                    },
                    onOpenServers = { navController.navigate("servers") }
                )
            }
            composable(
                route = Routes.SETTINGS_PAGE,
                arguments = listOf(navArgument("page") { type = NavType.StringType }),
                enterTransition = {
                    slideInHorizontally(
                        animationSpec = tween(NavMotion.PAGE_MILLIS, easing = PageEasing),
                        initialOffsetX = { width -> width }
                    )
                },
                exitTransition = { depthOut() },
                popEnterTransition = { depthIn() },
                popExitTransition = {
                    slideOutHorizontally(
                        animationSpec = tween(NavMotion.PAGE_MILLIS, easing = PageEasing),
                        targetOffsetX = { width -> width }
                    )
                }
            ) { entry ->
                val page = entry.arguments?.getString("page")
                if (page == "log") {
                    LogRoute()
                } else {
                    SettingsRoute(
                        page = page,
                        onOpenPage = { nestedPage -> navController.navigate("settings/$nestedPage") },
                        onOpenServers = { navController.navigate("servers") }
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
        ) {
            tech.sharko.vpn.ui.components.StructuralRule()
            BottomGridBar(
                cells = cells,
                currentRoute = selectedTab,
                onSelect = { cell ->
                    navController.navigate(cell.route) {
                        popUpTo(navController.graph.startDestinationId) { saveState = true }
                        launchSingleTop = true
                    }
                }
            )
        }
    }
        }
    }
}
