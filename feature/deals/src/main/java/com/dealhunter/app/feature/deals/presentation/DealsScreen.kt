package com.dealhunter.app.feature.deals.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.dealhunter.app.core.domain.model.Deal
import com.dealhunter.app.core.network.error.toUserMessage
import com.dealhunter.app.core.ui.components.ApiKeyLockedState
import com.dealhunter.app.core.ui.components.ErrorState
import com.dealhunter.app.core.ui.components.GameCard
import com.dealhunter.app.core.ui.components.GameCardSkeleton
import com.dealhunter.app.core.ui.components.ViewMode
import com.dealhunter.app.core.ui.components.ViewToggleFab
import com.dealhunter.app.feature.deals.presentation.components.FilterBottomSheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DealsScreen(
    modifier: Modifier = Modifier,
    onGameClick: (String) -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    viewModel: DealsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val deals = viewModel.deals.collectAsLazyPagingItems()

    if (uiState.showFilterSheet) {
        FilterBottomSheet(
            currentFilter = uiState.activeFilters,
            availableStores = uiState.availableStores,
            onApply = viewModel::onFilterChanged,
            onDismiss = viewModel::onHideFilterSheet,
            keyshopEnabled = uiState.keyshopEnabled,
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Deals") },
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                    ),
                actions = {
                    IconButton(onClick = viewModel::onShowFilterSheet) {
                        Icon(Icons.Default.FilterList, contentDescription = "Filtros")
                    }
                },
            )
        },
        floatingActionButton = {
            ViewToggleFab(
                currentMode = uiState.viewMode,
                onClick = viewModel::onToggleViewMode,
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { paddingValues ->
        if (!uiState.isItadConfigured) {
            ApiKeyLockedState(
                apiName = "ITAD",
                onConfigureClick = onNavigateToSettings,
                modifier = modifier.fillMaxSize().padding(paddingValues),
            )
            return@Scaffold
        }

        PullToRefreshBox(
            isRefreshing = deals.loadState.refresh is LoadState.Loading && deals.itemCount > 0,
            onRefresh = { deals.refresh() },
            modifier = modifier.fillMaxSize().padding(paddingValues),
        ) {
            when {
                deals.loadState.refresh is LoadState.Loading && deals.itemCount == 0 ->
                    if (uiState.viewMode == ViewMode.GRID) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(6) { GameCardSkeleton(modifier = Modifier.fillMaxWidth()) }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(5) { GameCardSkeleton(modifier = Modifier.fillMaxWidth()) }
                        }
                    }
                deals.loadState.refresh is LoadState.Error ->
                    ErrorState(
                        message = (deals.loadState.refresh as LoadState.Error).error.toUserMessage(),
                        onRetry = { deals.retry() },
                        modifier = Modifier.align(Alignment.Center),
                    )
                deals.loadState.refresh is LoadState.NotLoading && deals.itemCount == 0 ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Nenhum deal encontrado",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Tente ajustar os filtros",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                            )
                        }
                    }
                else -> {
                    if (uiState.viewMode == ViewMode.GRID) {
                        DealsGrid(deals = deals, onGameClick = onGameClick)
                    } else {
                        DealsList(deals = deals, onGameClick = onGameClick)
                    }
                }
            }
        }
    }
}

@Composable
private fun DealsGrid(
    deals: LazyPagingItems<Deal>,
    onGameClick: (String) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(
            count = deals.itemCount,
            key = deals.itemKey { it.id },
        ) { index ->
            deals[index]?.let { deal ->
                GameCard(
                    deal = deal,
                    onClick = { onGameClick(deal.gameId) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        if (deals.loadState.append is LoadState.Loading) {
            item {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }
        if (deals.loadState.append is LoadState.Error) {
            item {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TextButton(onClick = { deals.retry() }) { Text("Tentar novamente") }
                }
            }
        }
    }
}

@Composable
private fun DealsList(
    deals: LazyPagingItems<Deal>,
    onGameClick: (String) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(
            count = deals.itemCount,
            key = deals.itemKey { it.id },
        ) { index ->
            deals[index]?.let { deal ->
                GameCard(
                    deal = deal,
                    onClick = { onGameClick(deal.gameId) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        if (deals.loadState.append is LoadState.Loading) {
            item {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }
        if (deals.loadState.append is LoadState.Error) {
            item {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TextButton(onClick = { deals.retry() }) { Text("Tentar novamente") }
                }
            }
        }
    }
}
