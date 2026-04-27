package com.dealhunter.app.feature.stores.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dealhunter.app.core.domain.model.UiState
import com.dealhunter.app.core.ui.components.EmptyState
import com.dealhunter.app.core.ui.components.ErrorState
import com.dealhunter.app.core.ui.components.ShimmerBox
import com.dealhunter.app.core.ui.theme.DealHunterTheme
import com.dealhunter.app.feature.stores.presentation.components.StoreCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoresScreen(
    modifier: Modifier = Modifier,
    onStoreClick: (String) -> Unit = {},
    viewModel: StoresViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Lojas") },
                actions = {
                    val nextMode =
                        if (uiState.sortMode == SortMode.POPULAR) {
                            SortMode.ALPHABETICAL
                        } else {
                            SortMode.POPULAR
                        }
                    IconButton(onClick = { viewModel.onSortModeChanged(nextMode) }) {
                        if (uiState.sortMode == SortMode.POPULAR) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                contentDescription = "Ordenar por popularidade (atual). Toque para alfabético.",
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.SortByAlpha,
                                contentDescription = "Ordem alfabética (atual). Toque para popularidade.",
                            )
                        }
                    }
                },
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                    ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { paddingValues ->
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = viewModel::onRefresh,
            modifier = modifier.fillMaxSize().padding(paddingValues),
        ) {
            when (val state = uiState.stores) {
                is UiState.Loading -> StoresLoading()
                is UiState.Error ->
                    ErrorState(
                        message = state.message,
                        onRetry = viewModel::onRefresh,
                    )
                is UiState.Success -> {
                    if (state.data.isEmpty()) {
                        EmptyState(
                            title = "Nenhuma loja disponível",
                            description = "Tente recarregar puxando a tela para baixo.",
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(state.data, key = { it.id }) { store ->
                                StoreCard(
                                    store = store,
                                    onClick = { onStoreClick(store.id) },
                                )
                            }
                        }
                    }
                }
                else -> Unit
            }
        }
    }
}

@Composable
private fun StoresLoading() {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        repeat(8) {
            Box(
                modifier = Modifier.fillMaxWidth().height(80.dp),
                contentAlignment = Alignment.Center,
            ) {
                ShimmerBox(modifier = Modifier.fillMaxWidth(), height = 80.dp)
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF080B14)
@Composable
private fun StoresScreenPreview() {
    DealHunterTheme {
        StoresScreen()
    }
}
