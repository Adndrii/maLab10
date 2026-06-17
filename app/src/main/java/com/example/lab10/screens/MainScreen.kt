package com.example.lab10.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.lab10.FinanceApplication
import com.example.lab10.navigation.NestedScreen
import com.example.lab10.navigation.TabScreen
import com.example.lab10.ui.theme.AppTheme
import com.example.lab10.ui.theme.ThemePreviews
import com.example.lab10.ui.theme.WindowWidthSizeClass
import com.example.lab10.ui.theme.rememberWindowWidthSizeClass
import com.example.lab10.viewmodel.GridViewModel
import com.example.lab10.viewmodel.ListViewModel
import com.example.lab10.viewmodel.PreferencesViewModel

private data class TabItem(
    val screen: TabScreen,
    val label: String,
    val icon: ImageVector
)

private val tabItems = listOf(
    TabItem(TabScreen.List,    "Список",  Icons.Filled.List),
    TabItem(TabScreen.Grid,    "Плитка",  Icons.Filled.GridView),
    TabItem(TabScreen.Profile, "Профіль", Icons.Filled.Person)
)

@Composable
fun MainScreen() {
    val app = LocalContext.current.applicationContext as FinanceApplication

    val listViewModel: ListViewModel =
        viewModel(factory = ListViewModel.factory(app.repository, app.preferencesRepository))
    val gridViewModel: GridViewModel =
        viewModel(factory = GridViewModel.factory(app.repository, app.preferencesRepository))
    val preferencesViewModel: PreferencesViewModel =
        viewModel(factory = PreferencesViewModel.factory(app.preferencesRepository))

    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                tabItems.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        when (selectedTab) {
            0 -> ListTabHost(viewModel = listViewModel, modifier = Modifier.padding(innerPadding))
            1 -> GridTabHost(viewModel = gridViewModel, modifier = Modifier.padding(innerPadding))
            2 -> ProfileScreen(viewModel = preferencesViewModel, modifier = Modifier.padding(innerPadding))
        }
    }
}

// Lab10 Task 1 & 5 — adaptive navigation host:
//   Compact/Medium → NavHost stack (list → detail → add_item)
//   Expanded       → side-by-side two-pane (list | detail)
@Composable
fun ListTabHost(viewModel: ListViewModel, modifier: Modifier = Modifier) {
    val windowSizeClass = rememberWindowWidthSizeClass()

    if (windowSizeClass == WindowWidthSizeClass.Expanded) {
        TwoPaneListLayout(viewModel = viewModel, modifier = modifier)
    } else {
        val listNavController = rememberNavController()
        NavHost(
            navController = listNavController,
            startDestination = "list_root",
            modifier = modifier.fillMaxSize()
        ) {
            composable("list_root") {
                ListScreen(
                    viewModel = viewModel,
                    onItemClick = { listNavController.navigate(NestedScreen.Detail.createRoute(it)) },
                    onAddClick  = { listNavController.navigate("add_item") }
                )
            }
            composable(
                route = NestedScreen.Detail.route,
                arguments = listOf(navArgument("itemId") { type = NavType.IntType })
            ) { back ->
                val itemId = back.arguments?.getInt("itemId") ?: 0
                DetailScreen(itemId = itemId, onBack = { listNavController.popBackStack() })
            }
            composable("add_item") {
                AddItemScreen(
                    viewModel = viewModel,
                    onNavigateBack = { listNavController.popBackStack() }
                )
            }
        }
    }
}

// Two-pane layout for tablets: list on the left (fixed 360 dp), detail on the right.
// AddItemScreen overlays the whole pane when the FAB is tapped.
@Composable
private fun TwoPaneListLayout(viewModel: ListViewModel, modifier: Modifier = Modifier) {
    var selectedItemId by remember { mutableStateOf<Int?>(null) }
    var showAddItem    by remember { mutableStateOf(false) }

    if (showAddItem) {
        AddItemScreen(
            viewModel = viewModel,
            onNavigateBack = { showAddItem = false }
        )
        return
    }

    Row(modifier = modifier.fillMaxSize()) {
        // Left pane — list (fixed 360 dp matches typical phone width)
        ListScreen(
            viewModel = viewModel,
            onItemClick = { selectedItemId = it },
            onAddClick  = { showAddItem = true },
            modifier    = Modifier.width(360.dp)
        )

        VerticalDivider()

        // Right pane — detail or placeholder
        Box(modifier = Modifier.fillMaxSize()) {
            val selId = selectedItemId
            if (selId != null) {
                // key() forces a new DetailViewModel when the selected item changes
                key(selId) {
                    DetailScreen(itemId = selId, onBack = { selectedItemId = null })
                }
            } else {
                EmptyDetailPane()
            }
        }
    }
}

@Composable
private fun EmptyDetailPane() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Filled.TouchApp,
                contentDescription = null,
                modifier = Modifier.size(56.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                "Оберіть операцію зі списку",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun GridTabHost(viewModel: GridViewModel, modifier: Modifier = Modifier) {
    val gridNavController = rememberNavController()
    NavHost(
        navController = gridNavController,
        startDestination = "grid_root",
        modifier = modifier.fillMaxSize()
    ) {
        composable("grid_root") {
            GridScreen(
                viewModel = viewModel,
                onItemClick = { gridNavController.navigate(NestedScreen.Detail.createRoute(it)) }
            )
        }
        composable(
            route = NestedScreen.Detail.route,
            arguments = listOf(navArgument("itemId") { type = NavType.IntType })
        ) { back ->
            val itemId = back.arguments?.getInt("itemId") ?: 0
            DetailScreen(itemId = itemId, onBack = { gridNavController.popBackStack() })
        }
    }
}

@ThemePreviews
@Composable
fun MainScreenPreview() {
    AppTheme { MainScreen() }
}
