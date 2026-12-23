package io.github.sachachtrl.droidpilot.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.github.sachachtrl.droidpilot.DroidPilotApplication
import io.github.sachachtrl.droidpilot.R
import io.github.sachachtrl.droidpilot.core.Collector
import io.github.sachachtrl.droidpilot.integrations.shizuku.ShizukuState

/** Only sections that work are listed; planned ones are added with their implementation. */
enum class Destination(
    val route: String,
    @param:StringRes val label: Int,
    /** Null for sections reached from the dashboard instead of the navigation bar. */
    @param:DrawableRes val icon: Int?,
) {
    Dashboard("dashboard", R.string.nav_dashboard, R.drawable.ic_dashboard),
    Device("device", R.string.nav_device, R.drawable.ic_device),
    Apps("apps", R.string.nav_apps, R.drawable.ic_apps),
    Battery("battery", R.string.nav_battery, R.drawable.ic_battery),
    Network("network", R.string.nav_network, R.drawable.ic_network),
    Extended("extended", R.string.nav_extended, null),
    Crashes("crashes", R.string.nav_crashes, null),
    Security("security", R.string.nav_security, null),
    Report("report", R.string.nav_report, null),
    About("about", R.string.nav_about, null),
}

private const val PACKAGE_ARG = "package"

@Composable
fun DroidPilotApp(application: DroidPilotApplication) {
    val navController = rememberNavController()
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route

    val device = collectorViewModel("device", application.deviceCollector)
    val apps = collectorViewModel("apps", application.appsCollector)
    val battery = collectorViewModel("battery", application.batteryCollector)
    val network = collectorViewModel("network", application.networkCollector)
    val security = collectorViewModel("security", application.securityCollector)
    val deviceState by device.state.collectAsStateWithLifecycle()
    val appsState by apps.state.collectAsStateWithLifecycle()
    val batteryState by battery.state.collectAsStateWithLifecycle()
    val networkState by network.state.collectAsStateWithLifecycle()
    val securityState by security.state.collectAsStateWithLifecycle()
    val shizukuState by application.shizuku.state.collectAsStateWithLifecycle()
    val extendedAccess = shizukuState == ShizukuState.READY

    Scaffold(
        bottomBar = {
            NavigationBar {
                Destination.entries.forEach { destination ->
                    val icon = destination.icon ?: return@forEach
                    NavigationBarItem(
                        selected = currentRoute?.substringBefore('/') == destination.route,
                        onClick = { navController.openTab(destination) },
                        icon = { Icon(painterResource(icon), contentDescription = null) },
                        label = {
                            Text(
                                stringResource(destination.label),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Destination.Dashboard.route,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
        ) {
            composable(Destination.Dashboard.route) {
                DashboardScreen(
                    device = deviceState,
                    apps = appsState,
                    battery = batteryState,
                    network = networkState,
                    security = securityState,
                    shizuku = shizukuState,
                    onRefresh = {
                        device.refresh()
                        apps.refresh()
                        battery.refresh()
                        network.refresh()
                        security.refresh()
                        application.shizuku.refresh()
                    },
                    onOpen = { navController.openTab(it) },
                )
            }
            composable(Destination.Device.route) { DeviceScreen(deviceState, device::refresh) }
            composable(Destination.Apps.route) {
                AppsScreen(appsState, apps::refresh) {
                    navController.navigate("${Destination.Apps.route}/$it")
                }
            }
            composable("${Destination.Apps.route}/{$PACKAGE_ARG}") { entry ->
                AppDetailScreen(
                    state = appsState,
                    packageName = entry.arguments?.getString(PACKAGE_ARG).orEmpty(),
                    onRefresh = apps::refresh,
                    onBack = { navController.popBackStack(Destination.Apps.route, inclusive = false) },
                )
            }
            composable(Destination.Battery.route) {
                // Created on this screen only, so privileged reads never run in the background.
                val usage = if (extendedAccess) {
                    collectorViewModel("usage", application.appBatteryUsageCollector)
                } else {
                    null
                }
                BatteryScreen(
                    state = batteryState,
                    onRefresh = battery::refresh,
                    usage = usage?.state?.collectAsStateWithLifecycle()?.value,
                    onRefreshUsage = { usage?.refresh() },
                    onOpenExtendedAccess = { navController.openTab(Destination.Extended) },
                )
            }
            composable(Destination.Extended.route) {
                ExtendedAccessScreen(
                    state = shizukuState,
                    onRefresh = application.shizuku::refresh,
                    onRequest = application.shizuku::requestPermission,
                )
            }
            composable(Destination.Crashes.route) {
                val crashes = if (extendedAccess) {
                    collectorViewModel("crashes", application.crashCollector)
                } else {
                    null
                }
                CrashesScreen(
                    state = crashes?.state?.collectAsStateWithLifecycle()?.value,
                    onRefresh = { crashes?.refresh() },
                    onOpenExtendedAccess = { navController.openTab(Destination.Extended) },
                )
            }
            composable(Destination.Network.route) { NetworkScreen(networkState, network::refresh) }
            composable(Destination.Security.route) { SecurityScreen(securityState, security::refresh) }
            composable(Destination.Report.route) {
                val report = viewModel { ReportViewModel(application.reportExporter) }
                ReportScreen(
                    state = report.state.collectAsStateWithLifecycle().value,
                    extendedAccess = extendedAccess,
                    onToggle = report::toggle,
                    onPrepare = report::prepare,
                    onSave = report::save,
                )
            }
            composable(Destination.About.route) { AboutScreen() }
        }
    }
}

/** Lives as long as the caller: the whole app at the root, or one screen inside a destination. */
@Composable
private fun <T> collectorViewModel(key: String, collector: Collector<T>): CollectorViewModel<T> =
    viewModel(key = key) { CollectorViewModel(collector) }

private fun NavHostController.openTab(destination: Destination) {
    // Already inside this section: return to its first screen.
    if (popBackStack(destination.route, inclusive = false)) return
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
