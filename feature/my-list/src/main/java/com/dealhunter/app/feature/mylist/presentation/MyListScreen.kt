package com.dealhunter.app.feature.mylist.presentation

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BookmarkRemove
import androidx.compose.material.icons.filled.NotificationAdd
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.dealhunter.app.core.domain.model.SavedGame
import com.dealhunter.app.core.domain.pricing.KeyshopStore
import com.dealhunter.app.core.domain.pricing.dealBadges
import com.dealhunter.app.core.domain.pricing.discountPercent
import com.dealhunter.app.core.domain.pricing.isPriceStale
import com.dealhunter.app.core.ui.components.BadgeType
import com.dealhunter.app.core.ui.components.DealBadge
import com.dealhunter.app.core.ui.components.ErrorState
import com.dealhunter.app.core.ui.components.PriceTag
import com.dealhunter.app.core.ui.components.PriceTagType
import com.dealhunter.app.core.ui.components.ViewMode
import com.dealhunter.app.core.ui.components.ViewToggleFab
import com.dealhunter.app.core.ui.theme.PriceCardSmallTextStyle
import com.dealhunter.app.core.ui.theme.PriceCardTextStyle
import com.dealhunter.app.core.ui.theme.SurfaceVariant
import com.dealhunter.app.core.ui.util.PriceFormatter
import com.dealhunter.app.feature.mylist.R
import com.dealhunter.app.feature.mylist.presentation.components.PriceAlertDialog

private val CyanAccent = Color(0xFF00E5C8)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyListScreen(
    modifier: Modifier = Modifier,
    onGameClick: (String) -> Unit = {},
    viewModel: MyListViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Dialog de alerta
    uiState.alertDialogState?.let { dialogState ->
        PriceAlertDialog(
            gameId = dialogState.gameId,
            gameTitle = dialogState.gameTitle,
            currentAlert = dialogState.currentAlert,
            stores = uiState.stores,
            onSave = { alert -> viewModel.saveAlert(alert) },
            onDelete = { viewModel.deleteAlert(dialogState.gameId) },
            onDismiss = { viewModel.dismissAlertDialog() },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Lista (${uiState.games.size})",
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                },
                actions = {
                    // Botão de ordenação
                    Box {
                        IconButton(onClick = { viewModel.onToggleSortMenu() }) {
                            Icon(
                                imageVector = Icons.Default.SwapVert,
                                contentDescription = "Ordenar",
                                tint = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                        SortDropdownMenu(
                            expanded = uiState.showSortMenu,
                            currentField = uiState.sortField,
                            currentDirection = uiState.sortDirection,
                            onSortChanged = viewModel::onSortChanged,
                            onDismiss = viewModel::onDismissSortMenu,
                        )
                    }
                    // Botão de alerta global
                    IconButton(onClick = { viewModel.openGlobalAlertDialog() }) {
                        Icon(
                            imageVector =
                                if (uiState.globalAlert?.isEnabled == true) {
                                    Icons.Default.Notifications
                                } else {
                                    Icons.Default.NotificationAdd
                                },
                            contentDescription = "Alerta global",
                            tint =
                                if (uiState.globalAlert?.isEnabled == true) {
                                    CyanAccent
                                } else {
                                    MaterialTheme.colorScheme.onBackground
                                },
                        )
                    }
                },
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
            )
        },
        floatingActionButton = {
            if (uiState.games.isNotEmpty()) {
                ViewToggleFab(
                    currentMode = uiState.viewMode,
                    onClick = viewModel::onToggleViewMode,
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier,
    ) { paddingValues ->
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = viewModel::onRefresh,
            modifier = Modifier.fillMaxSize().padding(paddingValues),
        ) {
            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) { CircularProgressIndicator() }
                }

                uiState.error != null -> {
                    ErrorState(
                        message = uiState.error ?: "",
                        onRetry = viewModel::onRefresh,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                uiState.games.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "💾",
                                style = MaterialTheme.typography.displayMedium,
                            )
                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = "Nenhum jogo salvo ainda",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Abra um jogo e toque em 💾 para salvar para ver depois, mesmo sem internet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                            )
                        }
                    }
                }

                else -> {
                    if (uiState.viewMode == ViewMode.GRID) {
                        SavedGamesGrid(
                            games = uiState.games,
                            matchingAlertGameIds = uiState.matchingAlertGameIds,
                            sortField = uiState.sortField,
                            sortDirection = uiState.sortDirection,
                            keyshopEnabled = uiState.keyshopEnabled,
                            onGameClick = onGameClick,
                            onDelete = viewModel::deleteGame,
                            onAlertClick = viewModel::openGameAlertDialog,
                        )
                    } else {
                        SavedGamesList(
                            games = uiState.games,
                            matchingAlertGameIds = uiState.matchingAlertGameIds,
                            sortField = uiState.sortField,
                            sortDirection = uiState.sortDirection,
                            keyshopEnabled = uiState.keyshopEnabled,
                            onGameClick = onGameClick,
                            onDelete = viewModel::deleteGame,
                            onAlertClick = viewModel::openGameAlertDialog,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SortDropdownMenu(
    expanded: Boolean,
    currentField: SortField,
    currentDirection: SortDirection,
    onSortChanged: (SortField, SortDirection) -> Unit,
    onDismiss: () -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
    ) {
        val options =
            listOf(
                Triple(SortField.DISCOUNT, SortDirection.DESCENDING, "Desconto (maior)"),
                Triple(SortField.DISCOUNT, SortDirection.ASCENDING, "Desconto (menor)"),
                Triple(SortField.PRICE, SortDirection.ASCENDING, "Preço (menor)"),
                Triple(SortField.PRICE, SortDirection.DESCENDING, "Preço (maior)"),
                Triple(SortField.ALPHABETICAL, SortDirection.ASCENDING, "A - Z"),
                Triple(SortField.ALPHABETICAL, SortDirection.DESCENDING, "Z - A"),
            )
        options.forEach { (field, direction, label) ->
            val isSelected = field == currentField && direction == currentDirection
            DropdownMenuItem(
                text = {
                    Text(
                        text = label,
                        color =
                            if (isSelected) {
                                CyanAccent
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    )
                },
                onClick = { onSortChanged(field, direction) },
                leadingIcon =
                    if (isSelected) {
                        {
                            Icon(
                                imageVector =
                                    if (direction == SortDirection.ASCENDING) {
                                        Icons.Default.ArrowUpward
                                    } else {
                                        Icons.Default.ArrowDownward
                                    },
                                contentDescription = null,
                                tint = CyanAccent,
                            )
                        }
                    } else {
                        null
                    },
            )
        }
    }
}

@Composable
private fun SavedGamesGrid(
    games: List<SavedGame>,
    matchingAlertGameIds: Set<String>,
    sortField: SortField,
    sortDirection: SortDirection,
    keyshopEnabled: Boolean,
    onGameClick: (String) -> Unit,
    onDelete: (String) -> Unit,
    onAlertClick: (String, String) -> Unit,
) {
    val gridState = rememberLazyGridState()
    LaunchedEffect(sortField, sortDirection) {
        gridState.scrollToItem(0)
    }
    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(games, key = { it.gameId }) { game ->
            SavedGameCard(
                game = game,
                hasMatchingAlert = game.gameId in matchingAlertGameIds,
                keyshopEnabled = keyshopEnabled,
                onClick = { onGameClick(game.gameId) },
                onDelete = { onDelete(game.gameId) },
                onAlertClick = { onAlertClick(game.gameId, game.title) },
            )
        }
    }
}

@Composable
private fun SavedGamesList(
    games: List<SavedGame>,
    matchingAlertGameIds: Set<String>,
    sortField: SortField,
    sortDirection: SortDirection,
    keyshopEnabled: Boolean,
    onGameClick: (String) -> Unit,
    onDelete: (String) -> Unit,
    onAlertClick: (String, String) -> Unit,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(sortField, sortDirection) {
        listState.scrollToItem(0)
    }
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(games, key = { it.gameId }) { game ->
            SavedGameCard(
                game = game,
                hasMatchingAlert = game.gameId in matchingAlertGameIds,
                keyshopEnabled = keyshopEnabled,
                onClick = { onGameClick(game.gameId) },
                onDelete = { onDelete(game.gameId) },
                onAlertClick = { onAlertClick(game.gameId, game.title) },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SavedGameCard(
    game: SavedGame,
    hasMatchingAlert: Boolean,
    keyshopEnabled: Boolean = true,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onAlertClick: () -> Unit,
) {
    val cheapest = game.prices.minByOrNull { it.current }
    val keyshopPrice = game.keyshopPrice
    // Só usa keyshop como "melhor preço" se a moeda for compatível com a loja mais barata —
    // comparar USD com BRL direto como Double causaria "melhor preço" enganoso para o usuário.
    val keyshopCurrencyCompatible =
        cheapest == null ||
            game.keyshopCurrency == null ||
            game.keyshopCurrency == cheapest.currency
    val useKeyshop =
        keyshopEnabled &&
            keyshopPrice != null &&
            !game.ignoreKeyshopFromBestPrice &&
            keyshopCurrencyCompatible &&
            (cheapest == null || keyshopPrice < cheapest.current)
    val displayPrice = if (useKeyshop) keyshopPrice else cheapest?.current
    val displayCurrency = if (useKeyshop) game.keyshopCurrency ?: "BRL" else cheapest?.currency ?: "BRL"
    val displayStoreName = if (useKeyshop) KeyshopStore.LABEL else cheapest?.storeName
    val discount =
        when {
            useKeyshop && keyshopPrice != null && cheapest != null && cheapest.regular > 0 ->
                discountPercent(keyshopPrice, cheapest.regular)
            else -> cheapest?.cut ?: 0
        }
    val isStale =
        game.prices.isNotEmpty() &&
            isPriceStale(game.pricesUpdatedAt?.toEpochMilli(), System.currentTimeMillis())

    Card(
        modifier =
            Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onClick,
                    onClickLabel = stringResource(R.string.a11y_open_game),
                    onLongClick = onAlertClick,
                    onLongClickLabel = stringResource(R.string.a11y_configure_alert),
                ),
        shape = RoundedCornerShape(12.dp),
        colors =
            CardDefaults.cardColors(
                containerColor = SurfaceVariant,
            ),
    ) {
        Column {
            // ── Image ──────────────────────────────────────
            Box {
                AsyncImage(
                    model =
                        ImageRequest
                            .Builder(LocalContext.current)
                            .data(game.localCoverPath ?: game.coverUrl)
                            .crossfade(true)
                            .build(),
                    contentDescription = game.title,
                    contentScale = ContentScale.Crop,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)),
                )
                // Delete button top-left
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.align(Alignment.TopStart),
                ) {
                    Icon(
                        Icons.Default.BookmarkRemove,
                        contentDescription = "Remover",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp),
                    )
                }
                // Badges (HOT, ATL, FREE)
                if (displayPrice != null) {
                    val atlPrice = game.allTimeLow?.price
                    // Quando keyshop é o preço exibido, as flags do ITAD referem-se a lojas
                    // ITAD (não ao keyshop), então usamos apenas a comparação com ATL histórico
                    val (isHot, isAtl) =
                        dealBadges(
                            currentPrice = displayPrice,
                            historicalLow = atlPrice,
                            flags = if (useKeyshop) emptyList() else game.prices.map { it.flag },
                        )
                    // Exige savings=100 para distinguir "jogo gratuito real" de "sem dados de preço"
                    // (price=0.0 pode indicar ausência de oferta, não jogo grátis).
                    val isFree = displayPrice == 0.0 && (cheapest?.cut == 100 || (useKeyshop && keyshopPrice == 0.0))
                    if (isHot || isAtl || isFree) {
                        Row(
                            modifier =
                                Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (isAtl) DealBadge(BadgeType.ATL)
                            if (isFree) DealBadge(BadgeType.FREE)
                            if (isHot) DealBadge(BadgeType.HOT)
                        }
                    }
                }
                // Discount badge top-right
                if (discount > 0) {
                    PriceTag(
                        price = "-$discount%",
                        type = PriceTagType.DISCOUNT,
                        modifier =
                            Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp),
                    )
                }
                // Botão de alerta (sempre visível): antes só havia o toque longo, invisível e inacessível.
                IconButton(
                    onClick = onAlertClick,
                    modifier = Modifier.align(Alignment.BottomEnd),
                ) {
                    Box(
                        modifier = Modifier.size(28.dp).background(Color(0xCC080B14), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (hasMatchingAlert) Icons.Default.Notifications else Icons.Default.NotificationsNone,
                            contentDescription =
                                stringResource(
                                    if (hasMatchingAlert) R.string.a11y_matching_alert else R.string.a11y_configure_alert,
                                ),
                            tint = if (hasMatchingAlert) CyanAccent else Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            // ── Info ───────────────────────────────────────
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                // Title
                Text(
                    text = game.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                // Store
                if (displayPrice != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = displayStoreName ?: "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (isStale && !useKeyshop) {
                            Text(
                                text = "· desatualizado",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    // Price row: current + original
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        PriceTag(
                            price = PriceFormatter.format(displayPrice, displayCurrency),
                            type =
                                if (displayPrice == 0.0) {
                                    PriceTagType.FREE
                                } else {
                                    PriceTagType.CURRENT
                                },
                            style = PriceCardTextStyle,
                        )
                        val regularPrice = cheapest?.regular
                        if (discount > 0 && regularPrice != null && regularPrice > displayPrice) {
                            PriceTag(
                                price = PriceFormatter.format(regularPrice, cheapest.currency),
                                type = PriceTagType.ORIGINAL,
                                style = PriceCardSmallTextStyle,
                            )
                        }
                    }
                } else {
                    Text(
                        text = "Carregando preços...",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
