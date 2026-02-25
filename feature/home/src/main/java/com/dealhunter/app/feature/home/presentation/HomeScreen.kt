package com.dealhunter.app.feature.home.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dealhunter.app.core.domain.model.Deal
import com.dealhunter.app.core.domain.model.UiState
import com.dealhunter.app.core.ui.components.ApiKeyLockedState
import com.dealhunter.app.core.ui.components.ErrorState
import com.dealhunter.app.core.ui.components.GameCard
import com.dealhunter.app.feature.home.presentation.components.ApiKeyBanner
import com.dealhunter.app.feature.home.presentation.components.HeroCarousel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    onGameClick: (String) -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onNavigateToDeals: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "DealHunter",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                },
                actions = {
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = "Configurações",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { paddingValues ->
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = viewModel::onRefresh,
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // API Key banner
                if (!uiState.isItadConfigured) {
                    ApiKeyBanner(
                        onConfigureClick = onNavigateToSettings,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Spacer(Modifier.height(4.dp))

                // Hero Carousel — top trending deals
                when (val state = uiState.heroDeals) {
                    is UiState.Loading -> Box(
                        modifier = Modifier.fillMaxWidth().height(220.dp),
                        contentAlignment = Alignment.Center,
                    ) { CircularProgressIndicator() }

                    is UiState.Success -> if (state.data.isNotEmpty()) {
                        HeroCarousel(
                            deals = state.data.take(5),
                            onDealClick = onGameClick,
                        )
                    }

                    is UiState.Locked -> ApiKeyLockedState(
                        apiName = "ITAD",
                        onConfigureClick = onNavigateToSettings,
                        modifier = Modifier.fillMaxWidth().height(220.dp).padding(16.dp),
                    )

                    is UiState.Error -> ErrorState(
                        message = state.message,
                        onRetry = viewModel::onRefresh,
                        modifier = Modifier.fillMaxWidth().height(220.dp).padding(16.dp),
                    )

                    else -> Unit
                }

                // Melhores Promoções — horizontal scroll
                when (val state = uiState.heroDeals) {
                    is UiState.Success -> if (state.data.isNotEmpty()) {
                        DealsRow(
                            title = "🔥 Melhores Promoções",
                            deals = state.data,
                            onDealClick = onGameClick,
                            onSeeAll = onNavigateToDeals,
                        )
                    }
                    else -> Unit
                }

                // Maiores Descontos (ATL / highest cut)
                when (val state = uiState.atlDeals) {
                    is UiState.Success -> if (state.data.isNotEmpty()) {
                        DealsRow(
                            title = "🏆 Maiores Descontos",
                            deals = state.data,
                            onDealClick = onGameClick,
                            onSeeAll = onNavigateToDeals,
                        )
                    }
                    is UiState.Loading -> Box(
                        modifier = Modifier.fillMaxWidth().height(180.dp),
                        contentAlignment = Alignment.Center,
                    ) { CircularProgressIndicator() }
                    else -> Unit
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun DealsRow(
    title: String,
    deals: List<Deal>,
    onDealClick: (String) -> Unit,
    onSeeAll: () -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            TextButton(onClick = onSeeAll) {
                Text("Ver tudo", color = Color(0xFF00E5C8))
            }
        }
        Spacer(Modifier.height(8.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(deals, key = { it.id }) { deal ->
                GameCard(
                    deal = deal,
                    onClick = { onDealClick(deal.gameId) },
                    modifier = Modifier.width(160.dp),
                )
            }
        }
    }
}
