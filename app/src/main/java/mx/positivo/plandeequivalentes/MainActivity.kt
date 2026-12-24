package mx.positivo.plandeequivalentes

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import mx.positivo.plandeequivalentes.ui.AboutScreen
import mx.positivo.plandeequivalentes.ui.DayScreen
import mx.positivo.plandeequivalentes.ui.MainViewModel
import mx.positivo.plandeequivalentes.ui.MainViewModelFactory
import mx.positivo.plandeequivalentes.ui.PlanViewScreen
import mx.positivo.plandeequivalentes.ui.ShoppingScreen
import mx.positivo.plandeequivalentes.ui.WeekScreen
import mx.positivo.plandeequivalentes.ui.theme.PlanDeEquivalentesTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as PlanApp
        setContent {
            PlanDeEquivalentesTheme {
                val vm: MainViewModel = viewModel(factory = MainViewModelFactory(app.repository, app.settings, app.seedImporter, app.backupRepository))
                val slots by vm.slots.collectAsStateWithLifecycle()
                val personas by vm.personas.collectAsStateWithLifecycle()
                val checks by vm.checks.collectAsStateWithLifecycle()
                val includedDays by vm.includedDays.collectAsStateWithLifecycle()
                val disabledTemplateGroups by vm.disabledTemplateGroups.collectAsStateWithLifecycle()
                val allocations by vm.allocations.collectAsStateWithLifecycle()
                LaunchedEffect(Unit) { vm.ensureSeeded() }
                AppScaffold(vm, slots, personas, checks, includedDays, disabledTemplateGroups, allocations)
            }
        }
    }
}

private sealed class Dest(val route: String) {
    data object Week : Dest("week")
    data object PlanView : Dest("plan-view")
    data object Day : Dest("day/{dayIndex}") { fun route(day: Int) = "day/$day" }
    data object Template : Dest("template")
    data object Shopping : Dest("shopping")
    data object About : Dest("about")
}

@Composable
private fun AppScaffold(
    vm: MainViewModel,
    slots: List<mx.positivo.plandeequivalentes.data.db.SlotWithFood>,
    personas: Int,
    checks: Map<String, Boolean>,
    includedDays: Set<Int>,
    disabledTemplateGroups: Set<String>,
    allocations: List<mx.positivo.plandeequivalentes.data.db.AllocationWithFood>,
) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination?.route
    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = current == Dest.Week.route || current?.startsWith("day") == true,
                    onClick = { nav.navigate(Dest.Week.route) { popUpTo(Dest.Week.route) { inclusive = false }; launchSingleTop = true } },
                    icon = { Icon(Icons.Filled.CalendarMonth, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_week)) }
                )
                NavigationBarItem(
                    selected = current == Dest.PlanView.route,
                    onClick = { nav.navigate(Dest.PlanView.route) { popUpTo(Dest.Week.route) { inclusive = false }; launchSingleTop = true } },
                    icon = { Icon(Icons.Filled.Visibility, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_plan_view)) }
                )
                NavigationBarItem(
                    selected = current == Dest.Shopping.route,
                    onClick = { nav.navigate(Dest.Shopping.route) { popUpTo(Dest.Week.route) { inclusive = false }; launchSingleTop = true } },
                    icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_shopping)) }
                )
                NavigationBarItem(
                    selected = current == Dest.About.route,
                    onClick = { nav.navigate(Dest.About.route) { popUpTo(Dest.Week.route) { inclusive = false }; launchSingleTop = true } },
                    icon = { Icon(Icons.Filled.Info, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_about)) }
                )
            }
        }
    ) { padding ->
        NavHost(navController = nav, startDestination = Dest.Week.route, modifier = Modifier.padding(padding)) {
            composable(Dest.Week.route) {
                WeekScreen(
                    slots = slots,
                    includedDays = includedDays,
                    onDayClick = { nav.navigate(Dest.Day.route(it)) },
                    onDayIncludedChange = vm::setDayIncluded,
                    onEditTemplate = { nav.navigate(Dest.Template.route) },
                )
            }
            composable(Dest.PlanView.route) {
                PlanViewScreen(
                    slots = slots,
                    allocations = allocations,
                    disabledTemplateGroups = disabledTemplateGroups,
                    includedDays = includedDays,
                )
            }
            composable(Dest.Day.route, arguments = listOf(navArgument("dayIndex") { type = NavType.IntType })) { entry ->
                val day = entry.arguments?.getInt("dayIndex") ?: 1
                DayScreen(
                    dayIndex = day,
                    slots = slots,
                    allocations = allocations,
                    disabledTemplateGroups = disabledTemplateGroups,
                    onBack = { nav.popBackStack() },
                    onAllocationsSelected = vm::setSlotAllocations,
                    loadFoods = vm::getItemsByGroup,
                )
            }
            composable(Dest.Template.route) {
                mx.positivo.plandeequivalentes.ui.TemplateScreen(
                    slots = slots,
                    disabledTemplateGroups = disabledTemplateGroups,
                    onBack = { nav.popBackStack() },
                    onPortionChange = vm::setTemplatePortions,
                    onDisabledChange = vm::setTemplateGroupDisabled,
                )
            }
            composable(Dest.Shopping.route) {
                ShoppingScreen(slots = slots, allocations = allocations, disabledTemplateGroups = disabledTemplateGroups, personas = personas, includedDays = includedDays, checks = checks, onPersonasChange = vm::setPersonas, onToggle = vm::setChecked)
            }
            composable(Dest.About.route) {
                val backupBusy by vm.backupBusy.collectAsStateWithLifecycle()
                val backupMessage by vm.backupMessage.collectAsStateWithLifecycle()
                val pendingRestore by vm.pendingRestore.collectAsStateWithLifecycle()
                AboutScreen(
                    backupBusy = backupBusy,
                    backupMessage = backupMessage,
                    pendingRestore = pendingRestore,
                    onExportBackup = vm::exportBackup,
                    onPrepareRestore = vm::prepareRestore,
                    onConfirmRestore = vm::confirmRestore,
                    onCancelRestore = vm::cancelRestore,
                    onClearBackupMessage = vm::clearBackupMessage,
                )
            }
        }
    }
}
