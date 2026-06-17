package com.example.lab10.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.lab10.FinanceApplication
import com.example.lab10.data.Currency
import com.example.lab10.model.FinanceItem
import com.example.lab10.ui.theme.AppTheme
import com.example.lab10.ui.theme.ExtendedTheme
import com.example.lab10.ui.theme.ThemePreviews
import com.example.lab10.viewmodel.ListUiState
import com.example.lab10.viewmodel.ListViewModel

// Lab10 Task 1 — ListScreen now accepts onAddClick so ListTabHost can route to AddItemScreen
// and modifier so the two-pane layout can constrain its width.
@Composable
fun ListScreen(
    viewModel: ListViewModel,
    onItemClick: (Int) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState             by viewModel.uiState.collectAsStateWithLifecycle()
    val filteredItems        by viewModel.filteredItems.collectAsStateWithLifecycle()
    val filterState          by viewModel.filterState.collectAsStateWithLifecycle()
    val currency             by viewModel.currency.collectAsStateWithLifecycle()
    val operationInProgress  by viewModel.operationInProgress.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.events.collect { message -> snackbarHostState.showSnackbar(message) }
    }

    when (val state = uiState) {
        is ListUiState.Loading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        is ListUiState.Error -> {
            Column(
                modifier = modifier.fillMaxSize().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("Не вдалося завантажити дані", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.error)
                Spacer(modifier = Modifier.height(8.dp))
                Text(state.message, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(24.dp))
                Button(onClick = { viewModel.refresh() }) { Text("Повторити") }
            }
        }

        is ListUiState.Content -> {
            Scaffold(
                modifier = modifier,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                floatingActionButton = {
                    // Lab10 Task 2 — FAB now navigates to the full AddItemScreen
                    FloatingActionButton(onClick = onAddClick) {
                        Icon(Icons.Filled.Add, contentDescription = "Додати операцію")
                    }
                }
            ) { innerPadding ->
                Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    if (state.isOffline) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.errorContainer)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Офлайн режим: показано збережені дані",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }

                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text("Фінансові операції", style = MaterialTheme.typography.titleLarge)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            viewModel.filterCategories.forEach { category ->
                                FilterChip(
                                    selected = filterState == category,
                                    onClick = { viewModel.setFilter(category) },
                                    label = { Text(category) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Відображено: ${filteredItems.size} операцій",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    HorizontalDivider()

                    if (filteredItems.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                "Операцій не знайдено",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filteredItems, key = { it.id }) { item ->
                                FinanceListItem(
                                    item = item,
                                    currency = currency,
                                    deleteEnabled = !operationInProgress,
                                    onClick = { onItemClick(item.id) },
                                    onToggleFavorite = { viewModel.toggleFavorite(item) },
                                    onDelete = { viewModel.deleteItem(item) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FinanceListItem(
    item: FinanceItem,
    currency: Currency,
    deleteEnabled: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit
) {
    val accentColor      = if (item.isExpense) ExtendedTheme.colors.expense else ExtendedTheme.colors.income
    val containerColor   = if (item.isExpense) ExtendedTheme.colors.expenseContainer else ExtendedTheme.colors.incomeContainer
    val onContainerColor = if (item.isExpense) ExtendedTheme.colors.onExpenseContainer else ExtendedTheme.colors.onIncomeContainer

    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = if (item.isExpense) Icons.Filled.TrendingDown else Icons.Filled.TrendingUp,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(item.title, style = MaterialTheme.typography.titleSmall, color = onContainerColor)
                    Text(item.date, style = MaterialTheme.typography.bodySmall, color = onContainerColor)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (item.isExpense) "- ${item.amount} ${currency.symbol}" else "+ ${item.amount} ${currency.symbol}",
                    style = MaterialTheme.typography.titleSmall,
                    color = accentColor
                )
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (item.isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                        contentDescription = if (item.isFavorite) "Прибрати з обраних" else "Додати в обрані",
                        tint = accentColor
                    )
                }
                IconButton(onClick = onDelete, enabled = deleteEnabled) {
                    Icon(Icons.Filled.Delete, contentDescription = "Видалити", tint = onContainerColor)
                }
            }
        }
    }
}

@ThemePreviews
@Composable
fun ListScreenPreview() {
    val app = LocalContext.current.applicationContext as FinanceApplication
    AppTheme {
        ListScreen(
            viewModel = viewModel(factory = ListViewModel.factory(app.repository, app.preferencesRepository)),
            onItemClick = {},
            onAddClick = {}
        )
    }
}
