package com.dealhunter.app.feature.freegames.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dealhunter.app.core.domain.model.Deal
import com.dealhunter.app.core.domain.model.Game
import com.dealhunter.app.core.domain.model.UiState
import com.dealhunter.app.core.ui.components.ErrorState
import com.dealhunter.app.core.ui.components.GameCard
import com.dealhunter.app.core.ui.util.openUriSafe

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FreeGamesScreen(
    modifier: Modifier = Modifier,
    onGameClick: (String) -> Unit = {},
    viewModel: FreeGamesViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current

    // Epic and GamerPower deals use non-ITAD IDs — open their URL in browser
    fun openDealUrl(dealUrl: String) {
        if (dealUrl.isNotEmpty()) uriHandler.openUriSafe(context, dealUrl)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Gratuitos") },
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
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Spacer(Modifier.height(4.dp))

                // ── Epic Games Store ────────────────────────────────────────────
                SectionHeader(title = "🎁 Epic Games — Grátis Esta Semana")
                when (val state = uiState.epicGames) {
                    is UiState.Loading -> LoadingRow()
                    is UiState.Error -> ErrorSection(state.message, viewModel::onRefresh)
                    is UiState.Success -> {
                        if (state.data.isEmpty()) {
                            EmptySection("Nenhum jogo gratuito na Epic esta semana")
                        } else {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(state.data, key = { it.id }) { deal ->
                                    GameCard(
                                        deal = deal,
                                        onClick = { openDealUrl(deal.dealUrl) },
                                        modifier = Modifier.width(180.dp),
                                    )
                                }
                            }
                        }
                    }
                    else -> Unit
                }

                // ── Giveaways Ativos ────────────────────────────────────────────
                SectionHeader(title = "🎮 Giveaways Ativos")
                when (val state = uiState.giveaways) {
                    is UiState.Loading -> LoadingRow()
                    is UiState.Error -> ErrorSection(state.message, viewModel::onRefresh)
                    is UiState.Success -> {
                        if (state.data.isEmpty()) {
                            EmptySection("Nenhum giveaway ativo no momento")
                        } else {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(state.data, key = { it.id }) { deal ->
                                    GameCard(
                                        deal = deal,
                                        onClick = { openDealUrl(deal.dealUrl) },
                                        modifier = Modifier.width(180.dp),
                                    )
                                }
                            }
                        }
                    }
                    else -> Unit
                }

                // ── Free to Play ────────────────────────────────────────────────
                SectionHeader(title = "🆓 Free to Play")
                when (val state = uiState.f2pGames) {
                    is UiState.Loading -> LoadingRow()
                    is UiState.Error -> ErrorSection(state.message, viewModel::onRefresh)
                    is UiState.Success -> {
                        if (state.data.isEmpty()) {
                            EmptySection("Nenhum jogo F2P disponível")
                        } else {
                            F2PGrid(
                                games = state.data,
                                onGameClick = { game ->
                                    if (game.gameUrl.isNotEmpty()) {
                                        uriHandler.openUriSafe(context, game.gameUrl)
                                    }
                                },
                            )
                        }
                    }
                    else -> Unit
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(horizontal = 16.dp),
    )
}

@Composable
private fun LoadingRow() {
    Box(
        modifier = Modifier.fillMaxWidth().height(160.dp),
        contentAlignment = Alignment.Center,
    ) { CircularProgressIndicator() }
}

@Composable
private fun EmptySection(message: String) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
        )
    }
}

@Composable
private fun ErrorSection(
    message: String,
    onRetry: () -> Unit,
) {
    ErrorState(
        message = message,
        onRetry = onRetry,
        modifier = Modifier.fillMaxWidth().height(160.dp).padding(16.dp),
    )
}

@Composable
private fun F2PGrid(
    games: List<Game>,
    onGameClick: (Game) -> Unit,
) {
    // Fixed-height grid to avoid nested scroll conflicts
    val rows = (games.size + 1) / 2
    val gridHeight = (rows * 220).dp

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier =
            Modifier
                .fillMaxWidth()
                .height(gridHeight),
        userScrollEnabled = false, // outer Column handles scrolling
    ) {
        items(games, key = { it.id }) { game ->
            val fakeDeal =
                Deal(
                    id = game.id,
                    gameId = game.id,
                    title = game.title,
                    coverUrl = game.coverUrl,
                    salePrice = 0.0,
                    normalPrice = 0.0,
                    savings = 100,
                    storeName = "F2P",
                    storeId = "f2p",
                    dealUrl = "",
                    isFree = true,
                )
            GameCard(
                deal = fakeDeal,
                onClick = { onGameClick(game) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
