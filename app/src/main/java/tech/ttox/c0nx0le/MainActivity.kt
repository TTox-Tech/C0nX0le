/*
 * Copyright (c) TTox.Tech — https://www.ttox.tech | contact@ttox.tech
 * C0nX0le — Adaptive Dual-Posture MainActivity (Landscape-Only Play Surface + Auto-Rotating Fluid Menus)
 */
package tech.ttox.c0nx0le

import android.Manifest
import android.app.Activity
import android.content.pm.ActivityInfo
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.serialization.Serializable
import tech.ttox.c0nx0le.model.RuntimePermissionType
import tech.ttox.c0nx0le.ui.components.AutoResizeText
import tech.ttox.c0nx0le.ui.components.C0nX0leMonogramIcon
import tech.ttox.c0nx0le.ui.components.ProminentDisclosureDialog
import tech.ttox.c0nx0le.ui.screens.AboutTToxScreen
import tech.ttox.c0nx0le.ui.screens.CommandHubScreen
import tech.ttox.c0nx0le.ui.screens.LayoutStudioScreen
import tech.ttox.c0nx0le.ui.screens.PlaySurfaceScreen
import tech.ttox.c0nx0le.ui.screens.SensorLabScreen
import tech.ttox.c0nx0le.ui.theme.C0nX0leTheme
import tech.ttox.c0nx0le.ui.theme.LocalC0nX0leColors
import tech.ttox.c0nx0le.ui.theme.rememberAdaptiveViewport
import tech.ttox.c0nx0le.viewmodel.C0nX0leViewModel

@Serializable
data object PlayRoute

@Serializable
data object HubRoute

@Serializable
data object StudioRoute

@Serializable
data object SensorLabRoute

@Serializable
data object AboutRoute

private data class ConsoleDockItem(
    val route: Any,
    val labelRes: Int,
    val icon: ImageVector,
    val tag: String
)

class MainActivity : ComponentActivity() {

    private val viewModel: C0nX0leViewModel by viewModels()
    private var isPlaySurfaceActive: Boolean = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        setContent {
            C0nX0leApp(
                viewModel = viewModel,
                onPlayModeChanged = { playActive ->
                    isPlaySurfaceActive = playActive
                    applyPostureAndSystemBars(playActive)
                }
            )
        }
        window.decorView.post {
            applyPostureAndSystemBars(isPlaySurfaceActive)
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            window.decorView.post { applyPostureAndSystemBars(isPlaySurfaceActive) }
        }
    }

    internal fun applyPostureAndSystemBars(playActive: Boolean) {
        val desiredOrientation = if (playActive) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        if (requestedOrientation != desiredOrientation) {
            requestedOrientation = desiredOrientation
        }

        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = false
        controller.isAppearanceLightNavigationBars = false
        if (playActive) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (viewModel.onHardwareKeyEvent(keyCode, isDown = true)) return true
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (viewModel.onHardwareKeyEvent(keyCode, isDown = false)) return true
        return super.onKeyUp(keyCode, event)
    }
}

@Composable
fun C0nX0leApp(
    viewModel: C0nX0leViewModel,
    onPlayModeChanged: (Boolean) -> Unit = {}
) {
    val activeProfile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val pendingDisclosure by viewModel.pendingDisclosure.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.onPermissionResultUpdated()
    }

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val dockItems = remember {
        listOf(
            ConsoleDockItem(PlayRoute, R.string.nav_play, Icons.Default.Gamepad, "nav_play"),
            ConsoleDockItem(HubRoute, R.string.nav_hub, Icons.Default.Hub, "nav_hub"),
            ConsoleDockItem(StudioRoute, R.string.nav_studio, Icons.Default.Tune, "nav_studio"),
            ConsoleDockItem(SensorLabRoute, R.string.nav_lab, Icons.Default.Sensors, "nav_lab"),
            ConsoleDockItem(AboutRoute, R.string.nav_about, Icons.Default.Info, "nav_about")
        )
    }

    C0nX0leTheme(skin = activeProfile.skin) {
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentDest = backStackEntry?.destination
        val isPlayRoute = currentDest == null || currentDest.hasRoute(PlayRoute::class)

        LaunchedEffect(isPlayRoute) {
            onPlayModeChanged(isPlayRoute)
            val act = context as? Activity
            if (act is MainActivity) {
                act.applyPostureAndSystemBars(isPlayRoute)
            }
        }

        fun navigateTo(route: Any) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val vp = rememberAdaptiveViewport(maxWidth, maxHeight)
            val showBottomBar = !isPlayRoute && vp.useBottomBar
            val showSideRail = !isPlayRoute && !vp.useBottomBar

            Scaffold(
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (showBottomBar) {
                        ConsoleBottomNavigationBar(
                            items = dockItems,
                            isSelected = { item -> currentDest?.hasRoute(item.route::class) == true },
                            onSelect = { item -> navigateTo(item.route) }
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (showSideRail) {
                        SlimAnodizedConsoleRail(
                            railWidth = vp.railWidth,
                            viewportHeight = vp.height,
                            items = dockItems,
                            isSelected = { item -> currentDest?.hasRoute(item.route::class) == true },
                            onSelect = { item -> navigateTo(item.route) }
                        )
                    }

                    val contentInsetsModifier = when {
                        isPlayRoute -> Modifier
                        showBottomBar -> Modifier
                            .windowInsetsPadding(
                                WindowInsets.statusBars.union(WindowInsets.displayCutout)
                                    .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                            )
                            .imePadding()
                        else -> Modifier
                            .windowInsetsPadding(
                                WindowInsets.statusBars
                                    .union(WindowInsets.navigationBars)
                                    .union(WindowInsets.displayCutout)
                                    .only(WindowInsetsSides.Top + WindowInsetsSides.Bottom + WindowInsetsSides.End)
                            )
                            .imePadding()
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .then(contentInsetsModifier)
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = PlayRoute
                        ) {
                            composable<PlayRoute> {
                                PlaySurfaceScreen(
                                    viewModel = viewModel,
                                    onOpenHub = { navigateTo(HubRoute) },
                                    onOpenStudio = { navigateTo(StudioRoute) },
                                    onOpenSensorLab = { navigateTo(SensorLabRoute) },
                                    onOpenAbout = { navigateTo(AboutRoute) }
                                )
                            }
                            composable<HubRoute> {
                                CommandHubScreen(
                                    viewModel = viewModel,
                                    onLaunchGamepad = { navigateTo(PlayRoute) },
                                    onOpenSensorLab = { navigateTo(SensorLabRoute) }
                                )
                            }
                            composable<StudioRoute> {
                                LayoutStudioScreen(viewModel = viewModel)
                            }
                            composable<SensorLabRoute> {
                                SensorLabScreen(viewModel = viewModel)
                            }
                            composable<AboutRoute> {
                                AboutTToxScreen()
                            }
                        }
                    }
                }
            }

            pendingDisclosure?.let { permType ->
                ProminentDisclosureDialog(
                    permissionType = permType,
                    onConfirm = {
                        viewModel.dismissDisclosure()
                        val perms = when (permType) {
                            RuntimePermissionType.BLUETOOTH_HID -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                arrayOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN)
                            } else emptyArray()
                            RuntimePermissionType.MICROPHONE_LOCAL -> arrayOf(Manifest.permission.RECORD_AUDIO)
                            RuntimePermissionType.CAMERA_LOCAL -> arrayOf(Manifest.permission.CAMERA)
                        }
                        if (perms.isNotEmpty()) {
                            permissionLauncher.launch(perms)
                        } else {
                            viewModel.onPermissionResultUpdated()
                        }
                    },
                    onDismiss = { viewModel.dismissDisclosure() }
                )
            }
        }
    }
}

/**
 * Gold-Standard Material 3 Bottom Navigation Bar for Portrait & Compact screens.
 * Provides >= 56dp thumb-reachable targets, active cyan capsule highlight, and safe nav-bar insets.
 */
@Composable
private fun ConsoleBottomNavigationBar(
    items: List<ConsoleDockItem>,
    isSelected: (ConsoleDockItem) -> Boolean,
    onSelect: (ConsoleDockItem) -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val ext = LocalC0nX0leColors.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(ext.bezelHairline)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val selected = isSelected(item)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelect(item) }
                        .padding(vertical = 4.dp)
                        .testTag(item.tag),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) primary.copy(alpha = 0.16f) else Color.Transparent)
                            .padding(horizontal = 16.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = stringResource(item.labelRes),
                            tint = if (selected) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    AutoResizeText(
                        text = stringResource(item.labelRes),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        minFontSize = 9.sp
                    )
                }
            }
        }
    }
}

/**
 * Anodized Matte Aluminum Left Navigation Rail for Landscape & Tablet viewports (>= 600dp).
 */
@Composable
private fun SlimAnodizedConsoleRail(
    railWidth: Dp,
    viewportHeight: Dp,
    items: List<ConsoleDockItem>,
    isSelected: (ConsoleDockItem) -> Boolean,
    onSelect: (ConsoleDockItem) -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val ext = LocalC0nX0leColors.current

    val logoSize = (viewportHeight * 0.068f).coerceIn(22.dp, 32.dp)
    val itemHeight = ((viewportHeight * 0.78f) / items.size.coerceAtLeast(1)).coerceIn(48.dp, 68.dp)
    val iconSize = (itemHeight * 0.38f).coerceIn(18.dp, 24.dp)

    Row(
        modifier = Modifier
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .windowInsetsPadding(
                WindowInsets.statusBars
                    .union(WindowInsets.navigationBars)
                    .union(WindowInsets.displayCutout)
                    .only(WindowInsetsSides.Start + WindowInsetsSides.Vertical)
            )
    ) {
        Column(
            modifier = Modifier
                .width(railWidth)
                .fillMaxHeight()
                .padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            C0nX0leMonogramIcon(
                tint = primary,
                modifier = Modifier.size(logoSize)
            )
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .width(railWidth * 0.46f)
                    .height(1.dp)
                    .background(ext.bezelHairline)
            )
            Spacer(Modifier.height(6.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                items.forEach { item ->
                    val selected = isSelected(item)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .height(itemHeight)
                            .clickable { onSelect(item) }
                            .testTag(item.tag),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .width(3.dp)
                                    .height(itemHeight * 0.54f)
                                    .clip(RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp))
                                    .background(primary)
                            )
                        }
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) primary.copy(alpha = 0.14f) else Color.Transparent)
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = stringResource(item.labelRes),
                                tint = if (selected) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(iconSize)
                            )
                            Spacer(Modifier.height(2.dp))
                            AutoResizeText(
                                text = stringResource(item.labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                minFontSize = 8.5.sp
                            )
                        }
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(ext.bezelHairline)
        )
    }
}
