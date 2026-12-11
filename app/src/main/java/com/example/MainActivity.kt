package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.CivisWorkAuditScreen
import com.example.ui.screens.CivisWorkCnvScreen
import com.example.ui.screens.CivisWorkShieldScreen
import com.example.ui.theme.CivisWorkTheme
import com.example.ui.viewmodel.CivisWorkViewModel
import kotlinx.serialization.Serializable

@Serializable object ShieldRoute
@Serializable object CnvRoute
@Serializable object AuditRoute

private data class NavItem(
    val label: String,
    val icon: ImageVector,
    val route: Any,
    val tag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CivisWorkTheme {
                CivisWorkAppShell()
            }
        }
    }
}

@Composable
fun CivisWorkAppShell(vm: CivisWorkViewModel = viewModel()) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val acoustic by vm.acousticState.collectAsStateWithLifecycle()
    val shieldState by vm.shieldState.collectAsStateWithLifecycle()
    val zones by vm.zones.collectAsStateWithLifecycle()
    val incidents by vm.incidents.collectAsStateWithLifecycle()
    val healthyTeams by vm.healthyTeams.collectAsStateWithLifecycle()
    val satellites by vm.satellites.collectAsStateWithLifecycle()
    val snackMsg by vm.snackbarMessage.collectAsStateWithLifecycle()

    LaunchedEffect(snackMsg) {
        if (snackMsg != null) {
            snackbarHostState.showSnackbar(snackMsg!!)
            vm.clearSnackbar()
        }
    }

    val navItems = remember {
        listOf(
            NavItem("Escudo PRL", Icons.Default.Shield, ShieldRoute, "nav_shield"),
            NavItem("Copiloto CNV", Icons.Default.AutoFixHigh, CnvRoute, "nav_cnv"),
            NavItem("ITSS & Nodos", Icons.Default.VerifiedUser, AuditRoute, "nav_audit")
        )
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    val navigateTo: (Any) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        navItems.forEach { item ->
                            val selected = currentDest?.hasRoute(item.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label, maxLines = 1) },
                                modifier = Modifier.testTag(item.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        navItems.forEach { item ->
                            val selected = currentDest?.hasRoute(item.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label, maxLines = 1) },
                                modifier = Modifier.testTag(item.tag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ShieldRoute,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                ) {
                    composable<ShieldRoute> {
                        CivisWorkShieldScreen(
                            acoustic = acoustic,
                            shieldState = shieldState,
                            zones = zones,
                            incidents = incidents,
                            onSelectZone = vm::selectZone,
                            onSwitchAcousticMode = vm::switchAcousticMode,
                            onTogglePrlSignConfirmed = vm::togglePrlSignConfirmed,
                            onToggleEphemeralShield = vm::toggleEphemeralShield,
                            onProcessUtterance = vm::processEphemeralUtterance,
                            onToggleSilentSos = vm::toggleSilentSosPrl
                        )
                    }
                    composable<CnvRoute> {
                        CivisWorkCnvScreen(
                            lastCnvRewrite = shieldState.lastCnvRewrite,
                            healthyTeams = healthyTeams,
                            onAnalyzeAndRewriteCnv = vm::analyzeAndRewriteCnv,
                            onAwardHealthyTeam = vm::awardHealthyTeam
                        )
                    }
                    composable<AuditRoute> {
                        CivisWorkAuditScreen(
                            satellites = satellites,
                            incidents = incidents,
                            healthyTeams = healthyTeams,
                            currentAvgDb = acoustic.currentDb,
                            onTriggerSatellite = vm::triggerSatelliteStimulus,
                            onPurgeIncidents = vm::purgeIncidents
                        )
                    }
                }
            }
        }
    }
}
