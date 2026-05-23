package com.dealhunter.app.feature.gamedetail.presentation

import android.app.Activity
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.flowWithLifecycle
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.dealhunter.app.core.domain.model.AllTimeLow
import com.dealhunter.app.core.domain.model.CriticTier
import com.dealhunter.app.core.domain.model.Game
import com.dealhunter.app.core.domain.model.GameBundle
import com.dealhunter.app.core.domain.model.GameDlc
import com.dealhunter.app.core.domain.model.GameSubscription
import com.dealhunter.app.core.domain.model.GameTrailer
import com.dealhunter.app.core.domain.model.HltbTimes
import com.dealhunter.app.core.domain.model.KeyshopPrice
import com.dealhunter.app.core.domain.model.Price
import com.dealhunter.app.core.domain.model.PriceHistory
import com.dealhunter.app.core.domain.model.ProtonDbReport
import com.dealhunter.app.core.domain.model.SteamAchievements
import com.dealhunter.app.core.domain.model.SteamPackage
import com.dealhunter.app.core.domain.model.SteamPlayerStats
import com.dealhunter.app.core.domain.model.SteamUserReviews
import com.dealhunter.app.core.domain.model.TwitchStreamsSummary
import com.dealhunter.app.core.ui.components.BadgeType
import com.dealhunter.app.core.ui.components.DealBadge
import com.dealhunter.app.core.ui.components.PriceTag
import com.dealhunter.app.core.ui.components.PriceTagType
import com.dealhunter.app.core.ui.util.BestOffer
import com.dealhunter.app.core.ui.util.PriceFormatter
import com.dealhunter.app.core.ui.util.ShareUtil
import com.dealhunter.app.core.ui.util.resolveBestOffer
import com.dealhunter.app.feature.gamedetail.presentation.components.AchievementsBottomSheet
import com.dealhunter.app.feature.gamedetail.presentation.components.CategoryChip
import com.dealhunter.app.feature.gamedetail.presentation.components.HowLongToBeatErrorChip
import com.dealhunter.app.feature.gamedetail.presentation.components.HowLongToBeatSection
import com.dealhunter.app.feature.gamedetail.presentation.components.HowLongToBeatSectionPlaceholder
import com.dealhunter.app.feature.gamedetail.presentation.components.ProtonDbSection
import com.dealhunter.app.feature.gamedetail.presentation.components.SteamPlayersSection
import com.dealhunter.app.feature.gamedetail.presentation.components.TwitchStreamsSection
import com.dealhunter.app.feature.gamedetail.presentation.components.isAccessibilityCategory
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameDetailScreen(
    gameId: String = "",
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
    onMediaClick: (Int) -> Unit = {},
    onGameClick: (String) -> Unit = {},
    onHideBottomBar: () -> Unit = {},
    onShowBottomBar: () -> Unit = {},
    viewModel: GameDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var descriptionImageUrl by remember { mutableStateOf<String?>(null) }

    if (descriptionImageUrl != null) {
        BackHandler { descriptionImageUrl = null }
    }

    // flowWithLifecycle pausa a coleta enquanto a tela está em background — evita
    // disparar navegação quando o NavController ainda não está no estado STARTED
    // (cenário que estoura IllegalStateException).
    LaunchedEffect(lifecycle) {
        viewModel.dlcNavEvent
            .flowWithLifecycle(lifecycle, Lifecycle.State.STARTED)
            .catch { Timber.e(it, "dlcNavEvent flow falhou") }
            .collect { event ->
                runCatching {
                    when (event) {
                        is DlcNavEvent.InApp -> onGameClick(event.gameId)
                        is DlcNavEvent.External -> uriHandler.openUri(event.url)
                    }
                }.onFailure { Timber.e(it, "dlcNavEvent handler falhou") }
            }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            uiState.game?.title ?: if (uiState.isLoading) "Carregando..." else "Detalhes",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                        }
                    },
                    actions = {
                        val shareContext = LocalContext.current
                        val shareGame = uiState.game
                        val shareOffer = remember(
                            uiState.prices,
                            uiState.keyshopPrice,
                            uiState.ignoreKeyshopFromBestPrice,
                            uiState.allTimeLow,
                        ) {
                            resolveBestOffer(
                                prices = uiState.prices,
                                keyshopPrice = uiState.keyshopPrice,
                                ignoreKeyshopFromBestPrice = uiState.ignoreKeyshopFromBestPrice,
                                allTimeLow = uiState.allTimeLow,
                            )
                        }
                        if (shareGame != null && shareOffer != null) {
                            IconButton(
                                onClick = {
                                    ShareUtil.shareGameDeal(
                                        context = shareContext,
                                        game = shareGame,
                                        offer = shareOffer,
                                    )
                                },
                            ) {
                                Icon(
                                    Icons.Default.Share,
                                    contentDescription = "Compartilhar oferta",
                                    tint = MaterialTheme.colorScheme.onBackground,
                                )
                            }
                        }
                        if (uiState.isSaving) {
                            CircularProgressIndicator(modifier = Modifier.padding(12.dp).size(24.dp))
                        } else {
                            IconButton(onClick = viewModel::toggleSave) {
                                Icon(
                                    if (uiState.isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                    contentDescription = if (uiState.isSaved) "Remover da lista" else "Salvar na lista",
                                    tint =
                                        if (uiState.isSaved) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onBackground
                                        },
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
            modifier = modifier,
        ) { paddingValues ->
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
            ) {
                when {
                    uiState.isLoading -> {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    }

                    uiState.error != null && uiState.game == null -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center).padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = uiState.error ?: "Erro ao carregar",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Button(onClick = viewModel::retry) { Text("Tentar novamente") }
                        }
                    }

                    else -> {
                        GameDetailContent(
                            game = uiState.game,
                            prices = uiState.prices,
                            pricesError = uiState.pricesError,
                            allTimeLow = uiState.allTimeLow,
                            priceHistory = uiState.priceHistory,
                            screenshots = uiState.screenshots,
                            trailers = uiState.trailers,
                            onMediaClick = onMediaClick,
                            subscriptions = uiState.subscriptions,
                            bundles = uiState.bundles,
                            steamPackages = uiState.steamPackages,
                            isPackagesLoading = uiState.isPackagesLoading,
                            dlcs = uiState.dlcs,
                            isDlcsLoading = uiState.isDlcsLoading,
                            onDlcClick = viewModel::onDlcClick,
                            onPackageClick = viewModel::onPackageClick,
                            keyshopPrice = uiState.keyshopPrice,
                            isKeyshopLoading = uiState.isKeyshopLoading,
                            isSaved = uiState.isSaved,
                            ignoreKeyshopFromBestPrice = uiState.ignoreKeyshopFromBestPrice,
                            onToggleIgnoreKeyshop = viewModel::toggleIgnoreKeyshop,
                            hltbTimes = uiState.hltbTimes,
                            hltbLoading = uiState.hltbLoading,
                            hltbError = uiState.hltbError,
                            protonDbReport = uiState.protonDbReport,
                            twitchStreams = uiState.twitchStreams,
                            steamPlayerStats = uiState.steamPlayerStats,
                            steamUserReviews = uiState.steamUserReviews,
                            steamAchievements = uiState.steamAchievements,
                            isLoadingAchievements = uiState.isLoadingAchievements,
                            onLoadAchievements = viewModel::loadSteamAchievements,
                            onDescriptionImageClick = { descriptionImageUrl = it },
                        )
                    }
                }
            }
        }

        descriptionImageUrl?.let { url ->
            DescriptionImageOverlay(
                url = url,
                onDismiss = { descriptionImageUrl = null },
                onHideBottomBar = onHideBottomBar,
                onShowBottomBar = onShowBottomBar,
            )
        }
    } // fecha Box envolvente
}

@Composable
private fun GameDetailContent(
    game: Game?,
    prices: List<Price>,
    pricesError: Boolean = false,
    allTimeLow: AllTimeLow?,
    priceHistory: List<PriceHistory>,
    screenshots: List<String>,
    trailers: List<GameTrailer> = emptyList(),
    onMediaClick: (Int) -> Unit = {},
    subscriptions: List<GameSubscription> = emptyList(),
    bundles: List<GameBundle> = emptyList(),
    steamPackages: List<SteamPackage> = emptyList(),
    isPackagesLoading: Boolean = false,
    dlcs: List<GameDlc> = emptyList(),
    isDlcsLoading: Boolean = false,
    onDlcClick: (GameDlc) -> Unit = {},
    onPackageClick: (SteamPackage) -> Unit = {},
    keyshopPrice: KeyshopPrice? = null,
    isKeyshopLoading: Boolean = false,
    isSaved: Boolean = false,
    ignoreKeyshopFromBestPrice: Boolean = false,
    onToggleIgnoreKeyshop: () -> Unit = {},
    hltbTimes: HltbTimes? = null,
    hltbLoading: Boolean = false,
    hltbError: Boolean = false,
    protonDbReport: ProtonDbReport? = null,
    twitchStreams: TwitchStreamsSummary? = null,
    steamPlayerStats: SteamPlayerStats? = null,
    steamUserReviews: SteamUserReviews? = null,
    steamAchievements: SteamAchievements? = null,
    isLoadingAchievements: Boolean = false,
    onLoadAchievements: () -> Unit = {},
    onDescriptionImageClick: (String) -> Unit = {},
) {
    var showAchievementsSheet by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
    ) {
        // ── 1. Banner da capa ─────────────────────────────────────────────────
        // Banners do ITAD (banner600/400/300) são 16:9; height fixo no container
        // é necessário pois AsyncImage sem altura em Column scrollável fica height=0.
        val coverUrl = game?.coverUrl
        if (!coverUrl.isNullOrEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f),
            ) {
                AsyncImage(
                    model = ImageRequest
                        .Builder(LocalContext.current)
                        .data(coverUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { onDescriptionImageClick(coverUrl) },
                    placeholder = androidx.compose.ui.graphics.painter
                        .ColorPainter(
                            androidx.compose.ui.graphics
                                .Color(0xFF080B14),
                        ),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    MaterialTheme.colorScheme.background,
                                ),
                            ),
                        ),
                )
            }
        }

        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)) {
            // ── 2. Title + developer + genres ────────────────────────────────

            Text(
                text = game?.title ?: "",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )

            if (!game?.developer.isNullOrEmpty() || !game?.publisher.isNullOrEmpty()) {
                Spacer(Modifier.height(4.dp))
                val devInfo =
                    listOfNotNull(
                        game?.developer?.takeIf { it.isNotEmpty() },
                        game?.publisher?.takeIf { it.isNotEmpty() && it != game.developer },
                    ).joinToString(" · ")
                if (devInfo.isNotEmpty()) {
                    Text(
                        text = devInfo,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                    )
                }
            }

            game?.releaseDate?.let { epochMillis ->
                Spacer(Modifier.height(4.dp))
                val formatted =
                    Instant
                        .ofEpochMilli(epochMillis)
                        .atZone(ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale("pt", "BR")))
                Text(
                    text = "Lançamento: $formatted",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                )
            }

            if (!game?.shortDescription.isNullOrEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = game?.shortDescription ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                )
            }

            if (!game?.genres.isNullOrEmpty()) {
                Spacer(Modifier.height(8.dp))
                @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    game?.genres?.take(4)?.forEach { genre ->
                        SuggestionChip(
                            onClick = {},
                            label = { Text(genre, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
            }

            // ── 2b. Steam categories ──────────────────────────────────────────
            // Remove recursos de acessibilidade: filtro por ID (> 76) + palavras-chave na descrição.
            val steamCategories = game
                ?.steamCategories
                ?.filter { it.id <= 76 }
                ?.filterNot { isAccessibilityCategory(it) }
            if (!steamCategories.isNullOrEmpty()) {
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.10f),
                    thickness = 0.5.dp,
                )
                Spacer(Modifier.height(4.dp))
                var categoriesExpanded by rememberSaveable { mutableStateOf(false) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { categoriesExpanded = !categoriesExpanded },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Extension,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Recursos (${steamCategories.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Icon(
                        imageVector = if (categoriesExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (categoriesExpanded) "Recolher" else "Expandir",
                        tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                        modifier = Modifier.size(18.dp),
                    )
                }
                if (categoriesExpanded) {
                    Spacer(Modifier.height(4.dp))
                    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                    androidx.compose.foundation.layout.FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        steamCategories.forEach { category ->
                            CategoryChip(category)
                        }
                    }
                }
            }

            // ── 3. Reviews (Steam + OpenCritic) ─────────────────────────────

            val hasOpenCritic = game?.criticScore != null && (game.criticScore ?: 0) > 0
            if (steamUserReviews != null || hasOpenCritic) {
                Spacer(Modifier.height(16.dp))
                ReviewsSection(
                    steamUserReviews = steamUserReviews,
                    openCriticScore = game?.criticScore,
                    criticTier = game?.criticTier,
                )
            }

            // ── 3b. HowLongToBeat (opt-in via Settings) ─────────────────────
            when {
                hltbLoading -> {
                    Spacer(Modifier.height(16.dp))
                    HowLongToBeatSectionPlaceholder()
                }
                hltbTimes != null -> {
                    Spacer(Modifier.height(16.dp))
                    HowLongToBeatSection(hltbTimes)
                }
                hltbError -> {
                    Spacer(Modifier.height(16.dp))
                    HowLongToBeatErrorChip()
                }
            }

            // ── 3c. ProtonDB Steam Deck compatibility ───────────────────────
            if (protonDbReport != null) {
                Spacer(Modifier.height(16.dp))
                ProtonDbSection(protonDbReport)
            }

            // ── 3d. Steam — jogadores online ────────────────────────────────
            if (steamPlayerStats != null) {
                Spacer(Modifier.height(16.dp))
                SteamPlayersSection(steamPlayerStats)
            }

            // ── 5. Subscriptions ──────────────────────────────────────────────

            if (subscriptions.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                SubscriptionsSection(subscriptions)
            }

            // ── 5b. Twitch streams ao vivo ────────────────────────────────────
            if (twitchStreams != null) {
                Spacer(Modifier.height(16.dp))
                TwitchStreamsSection(twitchStreams)
            }
        }

        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
            // ── Carrossel de mídia (screenshots + trailers) ───────────────────
            val mediaItems: List<MediaItem> =
                trailers.map { MediaItem.Trailer(it) } +
                    screenshots.map { MediaItem.Image(it) }
            if (mediaItems.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                MediaCarousel(
                    items = mediaItems,
                    onItemClick = { onMediaClick(it) },
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(8.dp)),
                )
            }

            // ── 4. Conquistas Steam ───────────────────────────────────────────
            val achTotal = game?.achievementsHighlight?.total ?: 0
            if (achTotal > 0 && game?.steamAppId != null) {
                Spacer(Modifier.height(16.dp))
                OutlinedButton(
                    onClick = {
                        onLoadAchievements()
                        showAchievementsSheet = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Conquistas ($achTotal)")
                }
            }

            // ── 4b. Sobre o jogo ──────────────────────────────────────────────
            if (!game?.description.isNullOrEmpty()) {
                Spacer(Modifier.height(16.dp))
                DescriptionSection(
                    description = game?.description ?: "",
                    onImageClick = onDescriptionImageClick,
                )
            }

            // ── 4c. Requisitos do sistema ─────────────────────────────────────
            val minReqs = game?.minimumRequirements
            val recReqs = game?.recommendedRequirements
            if (!minReqs.isNullOrEmpty() || !recReqs.isNullOrEmpty()) {
                Spacer(Modifier.height(16.dp))
                SystemRequirementsSection(
                    minimum = minReqs.orEmpty(),
                    recommended = recReqs.orEmpty(),
                )
            }

            // ── 5c. Melhor oferta ─────────────────────────────────────────────
            val bestOffer = remember(prices, keyshopPrice, ignoreKeyshopFromBestPrice, allTimeLow) {
                resolveBestOffer(
                    prices = prices,
                    keyshopPrice = keyshopPrice,
                    ignoreKeyshopFromBestPrice = ignoreKeyshopFromBestPrice,
                    allTimeLow = allTimeLow,
                )
            }
            if (bestOffer != null) {
                Spacer(Modifier.height(16.dp))
                BestOfferCard(offer = bestOffer)
            }

            // ── 6. All-time low ───────────────────────────────────────────────

            if (allTimeLow != null) {
                Spacer(Modifier.height(16.dp))
                AllTimeLowCard(allTimeLow)
            }

            // ── 7. Active bundles ─────────────────────────────────────────────

            if (bundles.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                BundlesSection(bundles)
            }

            // ── 8. Steam Packages / Editions ──────────────────────────────────

            if (isPackagesLoading || steamPackages.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                SteamPackagesSection(
                    packages = steamPackages,
                    isLoading = isPackagesLoading,
                    onPackageClick = onPackageClick,
                )
            }

            // ── 9. DLCs ───────────────────────────────────────────────────────

            if (isDlcsLoading || dlcs.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                DlcsSection(
                    dlcs = dlcs,
                    isLoading = isDlcsLoading,
                    onDlcClick = onDlcClick,
                )
            }

            // ── 10. Price history chart ────────────────────────────────────────

            if (priceHistory.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                SectionTitle("📈 Histórico de preços")
                Spacer(Modifier.height(8.dp))
                PriceHistoryChart(
                    history = priceHistory,
                    allTimeLowPrice = allTimeLow?.price,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                )
            }

            // ── 9. Current prices ──────────────────────────────────────────────

            Spacer(Modifier.height(16.dp))
            SectionTitle("🏪 Preços atuais")
            Spacer(Modifier.height(8.dp))

            if (prices.isNotEmpty()) {
                prices.forEach { price ->
                    PriceRow(price = price)
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f),
                        thickness = 0.5.dp,
                    )
                }
            } else {
                Text(
                    text =
                        if (pricesError) {
                            "Erro ao carregar preços. Tente novamente mais tarde."
                        } else {
                            "Nenhum preço disponível no momento"
                        },
                    style = MaterialTheme.typography.bodySmall,
                    color =
                        if (pricesError) {
                            MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                        },
                )
            }

            // ── 10a. Keyshop prices (GG.deals) ────────────────────────────────

            if (isKeyshopLoading) {
                Spacer(Modifier.height(16.dp))
                SectionTitle("🔑 Melhor preço em Keyshops")
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            if (keyshopPrice != null) {
                Spacer(Modifier.height(16.dp))
                KeyshopPriceSection(
                    keyshopPrice = keyshopPrice,
                    isSaved = isSaved,
                    ignoreFromBestPrice = ignoreKeyshopFromBestPrice,
                    onToggleIgnore = onToggleIgnoreKeyshop,
                )
            }

            Spacer(Modifier.height(32.dp))
        }
    }

    if (showAchievementsSheet) {
        AchievementsBottomSheet(
            highlight = game?.achievementsHighlight,
            fullList = steamAchievements,
            isLoading = isLoadingAchievements,
            onDismiss = { showAchievementsSheet = false },
        )
    }
}

// ── Keyshop Price Section (GG.deals) ──────────────────────────────────────────

@Composable
private fun KeyshopPriceSection(
    keyshopPrice: KeyshopPrice,
    isSaved: Boolean = false,
    ignoreFromBestPrice: Boolean = false,
    onToggleIgnore: () -> Unit = {},
) {
    val uriHandler = LocalUriHandler.current
    val lowestRetailNote = keyshopPrice.historicalLow

    SectionTitle("🔑 Melhor preço em Keyshops")
    Spacer(Modifier.height(8.dp))
    Spacer(Modifier.height(2.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = PriceFormatter.format(keyshopPrice.currentPrice, keyshopPrice.currency),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            if (lowestRetailNote != null) {
                Text(
                    text = "Mín. histórico: ${PriceFormatter.format(lowestRetailNote, keyshopPrice.currency)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                )
            }
        }
        OutlinedButton(
            onClick = { runCatching { uriHandler.openUri(keyshopPrice.gameUrl) } },
        ) {
            Icon(
                Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text("Ver Keyshops")
        }
    }

    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Usar keyshop como melhor oferta",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "Quando desativado, o preço keyshop não é usado para destaque nos cards das listas",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
            )
        }
        Spacer(Modifier.width(8.dp))
        androidx.compose.material3.Switch(
            checked = !ignoreFromBestPrice,
            onCheckedChange = { onToggleIgnore() },
        )
    }

    Spacer(Modifier.height(6.dp))
    TextButton(
        onClick = { runCatching { uriHandler.openUri("https://gg.deals") } },
        contentPadding = androidx.compose.foundation.layout
            .PaddingValues(0.dp),
    ) {
        Text(
            text = "Preços por GG.Deals",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
        )
    }
}

// ── Media Carousel ─────────────────────────────────────────────────────────────

private sealed interface MediaItem {
    data class Image(
        val url: String,
    ) : MediaItem

    data class Trailer(
        val trailer: GameTrailer,
    ) : MediaItem
}

@Composable
private fun MediaCarousel(
    items: List<MediaItem>,
    onItemClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState { items.size }

    Box(modifier = modifier) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val item = items[page]
            val thumbnailUrl = when (item) {
                is MediaItem.Image -> item.url
                is MediaItem.Trailer -> item.trailer.thumbnailUrl
            }
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surface)
                        .clickable { onItemClick(page) },
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model =
                        ImageRequest
                            .Builder(LocalContext.current)
                            .data(thumbnailUrl)
                            .crossfade(true)
                            .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    error = androidx.compose.ui.graphics.painter
                        .ColorPainter(
                            androidx.compose.ui.graphics
                                .Color(0xFF080B14),
                        ),
                    placeholder = androidx.compose.ui.graphics.painter
                        .ColorPainter(
                            androidx.compose.ui.graphics
                                .Color(0xFF080B14),
                        ),
                )
                if (item is MediaItem.Trailer) {
                    Icon(
                        imageVector = Icons.Default.PlayCircle,
                        contentDescription = "Reproduzir trailer",
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(64.dp),
                    )
                }
            }
        }

        // Gradient overlay at bottom
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors =
                                listOf(
                                    Color.Transparent,
                                    MaterialTheme.colorScheme.background.copy(alpha = 0.8f),
                                ),
                        ),
                    ),
        )

        // Page indicators — janela deslizante de até 5 bolinhas
        if (items.size > 1) {
            val current = pagerState.currentPage
            val total = items.size
            val maxVisible = 5
            val visible = minOf(total, maxVisible)
            // A janela se desloca para manter a selecionada entre a 2ª e a 4ª bolinha
            val windowStart = (current - 2).coerceIn(0, total - visible)
            Row(
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(visible) { i ->
                    val pageIndex = windowStart + i
                    val isSelected = pageIndex == current
                    // Bolinhas nas bordas da janela ficam menores quando há mais conteúdo além
                    val isEdge = (i == 0 && windowStart > 0) || (i == visible - 1 && windowStart + visible < total)
                    val sizeDp = when {
                        isSelected -> 8.dp
                        isEdge -> 4.dp
                        else -> 5.dp
                    }
                    Box(
                        modifier =
                            Modifier
                                .size(sizeDp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        Color.White.copy(alpha = if (isEdge) 0.3f else 0.5f)
                                    },
                                ),
                    )
                }
            }
        }
    }
}

// ── Reviews Section ────────────────────────────────────────────────────────────

@Composable
private fun ReviewsSection(
    steamUserReviews: com.dealhunter.app.core.domain.model.SteamUserReviews?,
    openCriticScore: Int?,
    criticTier: CriticTier?,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            "Avaliações",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )

        // Steam reviews — recentes e totais
        steamUserReviews?.let { reviews ->
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SteamReviewRow(
                    label = "Global",
                    scoreText = steamReviewLabel(reviews.globalReviewScore),
                    percent = reviews.globalPositivePercent,
                    count = reviews.globalTotal,
                )
                val ptBrScore = reviews.ptBrReviewScore
                val ptBrPercent = reviews.ptBrPositivePercent
                if (ptBrScore != null && ptBrPercent != null) {
                    SteamReviewRow(
                        label = "Português (BR)",
                        scoreText = steamReviewLabel(ptBrScore),
                        percent = ptBrPercent,
                        count = reviews.ptBrTotal,
                    )
                }
            }
        }

        // OpenCritic score
        openCriticScore?.let { score ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    "OpenCritic",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val tierLabel =
                        criticTier?.let {
                            when (it) {
                                CriticTier.MIGHTY -> "Mighty"
                                CriticTier.STRONG -> "Strong"
                                CriticTier.FAIR -> "Fair"
                                CriticTier.WEAK -> "Weak"
                                CriticTier.UNKNOWN -> null
                            }
                        }
                    tierLabel?.let { label ->
                        Text(
                            label,
                            style = MaterialTheme.typography.labelSmall,
                            color = openCriticColor(score).copy(alpha = 0.8f),
                        )
                    }
                    Box(
                        modifier =
                            Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(openCriticColor(score).copy(alpha = 0.2f))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            "$score / 100",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = openCriticColor(score),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SteamReviewRow(
    label: String,
    scoreText: String,
    percent: Int,
    count: Int?,
) {
    val color = steamScoreColor(percent)
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                )
                Text(
                    text = scoreText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = color,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "$percent%",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = color,
                )
                count?.let {
                    Text(
                        text = "(${formatReviewCount(it)})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                    )
                }
            }
        }
        LinearProgressIndicator(
            progress = { percent / 100f },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp)),
            color = color,
            trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
            strokeCap = StrokeCap.Butt,
            gapSize = 0.dp,
            drawStopIndicator = {},
        )
    }
}

// Traduz review_score (escala 1-9 da Steam) para português.
// Usa o score da API em vez de faixas de percentual — a Steam considera também
// o volume de reviews ao determinar o label, não só o %.
private fun steamReviewLabel(reviewScore: Int): String = when (reviewScore) {
    9 -> "Extremamente Positivas"
    8 -> "Muito Positivas"
    7 -> "Principalmente Positivas"
    6 -> "Positivas"
    5 -> "Mistas"
    4 -> "Principalmente Negativas"
    3 -> "Negativas"
    2 -> "Muito Negativas"
    1 -> "Extremamente Negativas"
    else -> ""
}

// ── Description Section ───────────────────────────────────────────────────────

private sealed class DescriptionBlock {
    data class Text(
        val content: String,
    ) : DescriptionBlock()

    data class Image(
        val url: String,
        val widthPx: Int = 0,
        val heightPx: Int = 0,
    ) : DescriptionBlock()

    data class Video(
        val videoUrl: String,
        val posterUrl: String?,
        val widthPx: Int = 0,
        val heightPx: Int = 0,
    ) : DescriptionBlock()
}

// Regex compilados uma única vez — não recriados a cada parseDescriptionBlocks()
private val descImgRegex = Regex("""<img[^>]+src=["']([^"']+)["'][^>]*/?>""", RegexOption.IGNORE_CASE)
private val descVideoRegex = Regex("""<video[^>]*>.*?</video>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))

// Steam usa <picture><source srcset="...webp"><img src="...poster.avif"></picture> para clipes animados
private val descPictureRegex = Regex("""<picture[^>]*>.*?</picture>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
private val descSrcsetRegex = Regex("""srcset=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
private val descPosterRegex = Regex("""poster=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
private val descSrcRegex = Regex("""src=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
private val descVideoSourceRegex = Regex("""<source[^>]*>""", RegexOption.IGNORE_CASE)
private val descVideoFallbackRegex = Regex("""src=["']([^"']+\.(?:mp4|webm|mov|m4v)[^"']*)["']""", RegexOption.IGNORE_CASE)
private val descWidthRegex = Regex("""\bwidth=["']?(\d+)["']?""", RegexOption.IGNORE_CASE)
private val descHeightRegex = Regex("""\bheight=["']?(\d+)["']?""", RegexOption.IGNORE_CASE)

// Normaliza URLs de mídia: protocol-relative → https, entidades HTML decodificadas.
private fun normalizeDescMediaUrl(url: String): String = url
    .trim()
    .let { if (it.startsWith("//")) "https:$it" else it }
    .replace("&amp;", "&")

// Extrai a primeira URL de um valor srcset (ex: "url1 1x, url2 2x" → "url1").
private fun firstSrcsetUrl(srcset: String): String = srcset
    .split(",")
    .firstOrNull()
    ?.trim()
    ?.split("\\s+".toRegex())
    ?.firstOrNull()
    ?.trim() ?: srcset.trim()

private fun parseDescriptionBlocks(html: String): List<DescriptionBlock> {
    data class MediaMatch(
        val start: Int,
        val end: Int,
        val block: DescriptionBlock,
    )

    val matches = mutableListOf<MediaMatch>()
    // Intervalos dos elementos compostos (<video>, <picture>) para excluir <img> internas
    val containerRanges = mutableListOf<IntRange>()

    // <video> tags — extrai poster, URL do source e dimensões da tag.
    // Preferimos WebM/VP9: não tem moov-at-end e não exige alinhamento de bloco
    // (H.264 com dimensões não-múltiplas de 16 pode produzir frames pretos no
    // hardware decoder Samsung via crop rectangle mal aplicado).
    descVideoRegex.findAll(html).forEach { m ->
        containerRanges.add(m.range)
        val videoHtml = m.value
        val poster = descPosterRegex
            .find(videoHtml)
            ?.groupValues
            ?.get(1)
            ?.let { normalizeDescMediaUrl(it) }
        val sources = descVideoSourceRegex.findAll(videoHtml).toList()
        val videoSource = sources
            .firstOrNull { it.value.contains("video/webm", ignoreCase = true) }
            ?.let {
                descSrcRegex
                    .find(it.value)
                    ?.groupValues
                    ?.get(1)
                    ?.let { url -> normalizeDescMediaUrl(url) }
            }
            ?: sources
                .firstOrNull { it.value.contains("video/mp4", ignoreCase = true) }
                ?.let {
                    descSrcRegex
                        .find(it.value)
                        ?.groupValues
                        ?.get(1)
                        ?.let { url -> normalizeDescMediaUrl(url) }
                }
            ?: sources
                .firstOrNull()
                ?.let {
                    descSrcRegex
                        .find(it.value)
                        ?.groupValues
                        ?.get(1)
                        ?.let { url -> normalizeDescMediaUrl(url) }
                }
            ?: descVideoFallbackRegex
                .find(videoHtml)
                ?.groupValues
                ?.get(1)
                ?.let { normalizeDescMediaUrl(it) }
        val w = descWidthRegex
            .find(videoHtml)
            ?.groupValues
            ?.get(1)
            ?.toIntOrNull() ?: 0
        val h = descHeightRegex
            .find(videoHtml)
            ?.groupValues
            ?.get(1)
            ?.toIntOrNull() ?: 0
        if (videoSource != null) {
            matches.add(MediaMatch(m.range.first, m.range.last, DescriptionBlock.Video(videoSource, poster, w, h)))
        } else if (poster != null) {
            matches.add(MediaMatch(m.range.first, m.range.last, DescriptionBlock.Image(poster, w, h)))
        }
    }

    // <picture> tags — Steam usa esse padrão para WebP animada com poster AVIF estático.
    // Preferimos o srcset (WebP animada) sobre o <img src> (poster estático AVIF).
    descPictureRegex.findAll(html).forEach { m ->
        containerRanges.add(m.range)
        val pictureHtml = m.value
        val url = descSrcsetRegex
            .find(pictureHtml)
            ?.groupValues
            ?.get(1)
            ?.let { firstSrcsetUrl(it) }
            ?.let { normalizeDescMediaUrl(it) }
            ?: descSrcRegex
                .find(pictureHtml)
                ?.groupValues
                ?.get(1)
                ?.let { normalizeDescMediaUrl(it) }
        val w = descWidthRegex
            .find(pictureHtml)
            ?.groupValues
            ?.get(1)
            ?.toIntOrNull() ?: 0
        val h = descHeightRegex
            .find(pictureHtml)
            ?.groupValues
            ?.get(1)
            ?.toIntOrNull() ?: 0
        if (url != null) {
            matches.add(MediaMatch(m.range.first, m.range.last, DescriptionBlock.Image(url, w, h)))
        }
    }

    // <img> standalone — exclui as que estão dentro de <video> ou <picture>
    descImgRegex.findAll(html).forEach { m ->
        if (containerRanges.none { range -> m.range.first in range }) {
            val url = normalizeDescMediaUrl(m.groupValues[1])
            val tagHtml = m.value
            val w = descWidthRegex
                .find(tagHtml)
                ?.groupValues
                ?.get(1)
                ?.toIntOrNull() ?: 0
            val h = descHeightRegex
                .find(tagHtml)
                ?.groupValues
                ?.get(1)
                ?.toIntOrNull() ?: 0
            matches.add(MediaMatch(m.range.first, m.range.last, DescriptionBlock.Image(url, w, h)))
        }
    }

    matches.sortBy { it.start }

    val blocks = mutableListOf<DescriptionBlock>()
    var lastEnd = 0
    for (media in matches) {
        val before = html.substring(lastEnd, media.start)
        if (before.isNotBlank()) {
            val text = android.text.Html
                .fromHtml(before, android.text.Html.FROM_HTML_MODE_COMPACT)
                .toString()
                .trim()
            if (text.isNotBlank()) blocks.add(DescriptionBlock.Text(text))
        }
        blocks.add(media.block)
        lastEnd = media.end + 1
    }
    val remaining = html.substring(lastEnd)
    if (remaining.isNotBlank()) {
        val text = android.text.Html
            .fromHtml(remaining, android.text.Html.FROM_HTML_MODE_COMPACT)
            .toString()
            .trim()
        if (text.isNotBlank()) blocks.add(DescriptionBlock.Text(text))
    }
    return blocks.ifEmpty {
        val stripped = android.text.Html
            .fromHtml(html, android.text.Html.FROM_HTML_MODE_COMPACT)
            .toString()
            .trim()
        if (stripped.isNotBlank()) listOf(DescriptionBlock.Text(stripped)) else emptyList()
    }
}

@Composable
private fun DescriptionSection(
    description: String,
    onImageClick: (String) -> Unit = {},
) {
    val blocks = remember(description) { parseDescriptionBlocks(description) }
    val firstText = blocks.filterIsInstance<DescriptionBlock.Text>().firstOrNull()
    val hasMedia = blocks.any { it is DescriptionBlock.Image || it is DescriptionBlock.Video }
    val isExpandable = hasMedia || (firstText?.content?.length ?: 0) > 300
    var expanded by remember { mutableStateOf(false) }
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val coroutineScope = rememberCoroutineScope()

    Column(modifier = Modifier.bringIntoViewRequester(bringIntoViewRequester)) {
        SectionTitle("Sobre o jogo")
        Spacer(Modifier.height(6.dp))

        if (!expanded) {
            firstText?.let {
                Text(
                    text = it.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            blocks.forEachIndexed { index, block ->
                if (index > 0) Spacer(Modifier.height(8.dp))
                when (block) {
                    is DescriptionBlock.Text ->
                        Text(
                            text = block.content,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
                        )
                    is DescriptionBlock.Image -> {
                        val imgPlaceholder = androidx.compose.ui.graphics.painter
                            .ColorPainter(Color(0xFF1A1F2E))
                        val aspectMod = if (block.widthPx > 0 && block.heightPx > 0) {
                            Modifier.aspectRatio(block.widthPx.toFloat() / block.heightPx.toFloat())
                        } else {
                            Modifier
                        }
                        AsyncImage(
                            model = ImageRequest
                                .Builder(LocalContext.current)
                                .data(block.url)
                                .crossfade(true)
                                .build(),
                            contentDescription = null,
                            contentScale = ContentScale.FillWidth,
                            placeholder = imgPlaceholder,
                            error = imgPlaceholder,
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(aspectMod)
                                .clip(RoundedCornerShape(4.dp))
                                .clickable { onImageClick(block.url) },
                        )
                    }
                    is DescriptionBlock.Video ->
                        DescriptionVideoPlayer(
                            videoUrl = block.videoUrl,
                            posterUrl = block.posterUrl,
                            widthPx = block.widthPx,
                            heightPx = block.heightPx,
                        )
                }
            }
        }

        if (isExpandable) {
            TextButton(
                onClick = {
                    if (expanded) {
                        expanded = false
                        coroutineScope.launch {
                            bringIntoViewRequester.bringIntoView()
                        }
                    } else {
                        expanded = true
                    }
                },
                modifier = Modifier.align(Alignment.End),
            ) {
                Text(
                    text = if (expanded) "Mostrar menos" else "Mostrar mais",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

// ── System Requirements Section ──────────────────────────────────────────────

@Composable
private fun SystemRequirementsSection(
    minimum: String,
    recommended: String,
) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionTitle("Requisitos do Sistema")
            Icon(
                imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = if (expanded) "Recolher" else "Expandir",
                tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                modifier = Modifier.size(20.dp),
            )
        }
        if (expanded) {
            Spacer(Modifier.height(8.dp))
            if (minimum.isNotEmpty()) {
                RequirementsBlock(title = "Mínimos", content = minimum)
            }
            if (recommended.isNotEmpty()) {
                if (minimum.isNotEmpty()) Spacer(Modifier.height(10.dp))
                RequirementsBlock(title = "Recomendados", content = recommended)
            }
        }
    }
}

@Composable
private fun RequirementsBlock(
    title: String,
    content: String,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = content,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
        )
    }
}

// ── Description Video Player ─────────────────────────────────────────────────

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
private fun DescriptionVideoPlayer(
    videoUrl: String,
    posterUrl: String?,
    widthPx: Int = 0,
    heightPx: Int = 0,
) {
    val context = LocalContext.current
    val aspectRatio = if (widthPx > 0 && heightPx > 0) widthPx.toFloat() / heightPx else 16f / 9f
    // true quando o primeiro frame for renderizado; até lá o poster cobre o SurfaceView preto
    val isVideoReady = remember(videoUrl) { mutableStateOf(false) }
    val exoPlayer = remember(videoUrl) {
        val renderersFactory = DefaultRenderersFactory(context)
            .setEnableDecoderFallback(true)
        ExoPlayer.Builder(context, renderersFactory).build().apply {
            addListener(object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    Timber.w(error, "DescriptionVideoPlayer falhou: $videoUrl")
                    // Não esconder o player — o poster acima cobre o SurfaceView preto
                }

                override fun onRenderedFirstFrame() {
                    isVideoReady.value = true
                }
            })
            setMediaItem(
                androidx.media3.common.MediaItem
                    .fromUri(videoUrl),
            )
            repeatMode = ExoPlayer.REPEAT_MODE_ONE
            volume = 0f
            prepare()
            play()
        }
    }
    DisposableEffect(videoUrl) {
        onDispose { exoPlayer.release() }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .clip(RoundedCornerShape(4.dp)),
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
        // Poster em cima do AndroidView: cobre o SurfaceView preto antes do primeiro frame.
        // SurfaceView renderiza abaixo da janela, então o poster precisa ficar na frente.
        // Some quando onRenderedFirstFrame dispara; fica permanente se o vídeo falhar.
        if (!isVideoReady.value && posterUrl != null) {
            AsyncImage(
                model = posterUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

// ── Description Image Overlay ────────────────────────────────────────────────

@Composable
private fun DescriptionImageOverlay(
    url: String,
    onDismiss: () -> Unit,
    onHideBottomBar: () -> Unit = {},
    onShowBottomBar: () -> Unit = {},
) {
    DisposableEffect(Unit) {
        onHideBottomBar()
        onDispose { onShowBottomBar() }
    }

    val context = LocalContext.current
    val view = LocalView.current
    val activity = context as? Activity

    DisposableEffect(Unit) {
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }

    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    DisposableEffect(isLandscape) {
        val window = activity?.window
        val controller = window?.let { WindowInsetsControllerCompat(it, view) }
        if (isLandscape) {
            controller?.hide(WindowInsetsCompat.Type.systemBars())
            controller?.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        } else {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose { controller?.show(WindowInsetsCompat.Type.systemBars()) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        ZoomableDescriptionImage(
            url = url,
            modifier = Modifier.fillMaxSize(),
        )
        IconButton(
            onClick = onDismiss,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 8.dp, top = 40.dp)
                .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                .size(40.dp),
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Fechar",
                tint = Color.White,
            )
        }
    }
}

@Composable
private fun ZoomableDescriptionImage(
    url: String,
    modifier: Modifier = Modifier,
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .pointerInput("zoom_pan") {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val isMultiTouch = event.changes.size > 1
                        if (isMultiTouch || scale > 1f) {
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            scale = (scale * zoomChange).coerceIn(1f, 5f)
                            if (scale > 1f) {
                                offsetX += panChange.x
                                offsetY += panChange.y
                            } else {
                                offsetX = 0f
                                offsetY = 0f
                            }
                            event.changes.forEach { it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = ImageRequest
                .Builder(LocalContext.current)
                .data(url)
                .crossfade(true)
                .size(2400, 2400)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offsetX
                    translationY = offsetY
                },
        )
    }
}

// ── All-Time Low Card ─────────────────────────────────────────────────────────

@Composable
private fun AllTimeLowCard(atl: AllTimeLow) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text(
                text = "Mínimo histórico",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = atl.storeName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
            )
            if (atl.date > 0) {
                val dateStr =
                    Instant
                        .ofEpochMilli(atl.date)
                        .atZone(ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofPattern("MMM yyyy", java.util.Locale("pt", "BR")))
                Text(
                    text = dateStr,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.45f),
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (atl.cut > 0) {
                Text(
                    text = "-${atl.cut}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier =
                        Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
            Text(
                text = formatPrice(atl.price),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

// ── Best Offer Card ───────────────────────────────────────────────────────────

@Composable
private fun BestOfferCard(offer: BestOffer) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f))
                .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text(
                text = "Melhor oferta",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary,
            )
            Text(
                text = offer.storeName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (offer.cut > 0) {
                Text(
                    text = "-${offer.cut}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Bold,
                    modifier =
                        Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
            Text(
                text = formatPrice(offer.currentPrice, offer.currency),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
    }
}

// ── Price History Chart ───────────────────────────────────────────────────────

@Composable
private fun PriceHistoryChart(
    history: List<PriceHistory>,
    allTimeLowPrice: Double?,
    modifier: Modifier = Modifier,
) {
    // Group by store, pick up to 3 stores with most data points
    val storeLines =
        history
            .groupBy { it.storeId to it.storeName }
            .entries
            .sortedByDescending { it.value.size }
            .take(3)
            .map { (key, points) -> key.second to points.sortedBy { it.date } }

    val allPrices = history.map { it.price }
    if (allPrices.isEmpty()) return

    val rawMin = allTimeLowPrice?.let { minOf(allPrices.min(), it) } ?: allPrices.min()
    val rawMax = allPrices.max()
    if (rawMax <= rawMin) return

    val minP = rawMin * 0.92
    val maxP = rawMax * 1.08
    val priceRange = maxP - minP

    val allDates = history.map { it.date }
    val minD = allDates.min()
    val maxD = allDates.max()
    val dateRange = (maxD - minD).coerceAtLeast(1L).toFloat()

    val lineColors =
        listOf(
            Color(0xFF00E5C8), // cyan
            Color(0xFF7B61FF), // violet
            Color(0xFFFF9800), // orange
        )

    val primary = MaterialTheme.colorScheme.primary
    val onBg = MaterialTheme.colorScheme.onBackground

    Column {
        Canvas(modifier = modifier) {
            val padL = 16f
            val padR = 16f
            val padT = 8f
            val padB = 8f
            val cW = size.width - padL - padR
            val cH = size.height - padT - padB

            fun xOf(date: Long) = padL + (date - minD) / dateRange * cW

            fun yOf(price: Double) = padT + ((1.0 - (price - minP) / priceRange) * cH).toFloat()

            // Background grid lines (4 horizontal)
            repeat(5) { i ->
                val y = padT + i * cH / 4f
                drawLine(
                    color = Color(0x12FFFFFF),
                    start = Offset(padL, y),
                    end = Offset(padL + cW, y),
                    strokeWidth = 1f,
                )
            }

            // ATL dashed line
            if (allTimeLowPrice != null && allTimeLowPrice in minP..maxP) {
                val y = yOf(allTimeLowPrice)
                drawLine(
                    color = primary.copy(alpha = 0.4f),
                    start = Offset(padL, y),
                    end = Offset(padL + cW, y),
                    strokeWidth = 1.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 6f)),
                )
            }

            // Draw each store line with gradient fill
            storeLines.forEachIndexed { idx, (_, points) ->
                if (points.size < 2) return@forEachIndexed
                val color = lineColors.getOrElse(idx) { lineColors[0] }

                // Fill path (under the line)
                val fillPath =
                    Path().apply {
                        val first = points.first()
                        moveTo(xOf(first.date), yOf(first.price))
                        points.drop(1).forEach { p -> lineTo(xOf(p.date), yOf(p.price)) }
                        val last = points.last()
                        lineTo(xOf(last.date), padT + cH)
                        lineTo(xOf(first.date), padT + cH)
                        close()
                    }
                drawPath(
                    fillPath,
                    brush =
                        Brush.verticalGradient(
                            colors = listOf(color.copy(alpha = 0.3f), Color.Transparent),
                            startY = padT,
                            endY = padT + cH,
                        ),
                    style = Fill,
                )

                // Line path
                val linePath =
                    Path().apply {
                        val first = points.first()
                        moveTo(xOf(first.date), yOf(first.price))
                        points.drop(1).forEach { p -> lineTo(xOf(p.date), yOf(p.price)) }
                    }
                drawPath(
                    linePath,
                    color = color,
                    style =
                        Stroke(
                            width = 2.5f,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                )

                // Dots at each data point
                points.forEach { p ->
                    drawCircle(color, radius = 3.5f, center = Offset(xOf(p.date), yOf(p.price)))
                }
            }
        }

        // Legend
        if (storeLines.size > 1) {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            ) {
                storeLines.forEachIndexed { idx, (storeName, _) ->
                    val color = lineColors.getOrElse(idx) { lineColors[0] }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(color),
                        )
                        Text(
                            storeName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                        )
                    }
                }
            }
        }
    }
}

// ── Price Row ─────────────────────────────────────────────────────────────────

@Composable
private fun PriceRow(price: Price) {
    val uriHandler = LocalUriHandler.current
    val clipboard = LocalClipboardManager.current

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
    ) {
        // Main row: store info on the left, price + button on the right
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = price.storeName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                if (price.drm.isNotEmpty()) {
                    Text(
                        text = price.drm,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.45f),
                    )
                }
                val sl = price.storeLow
                if (sl != null && sl < price.current) {
                    Text(
                        text = "Mín. loja: ${formatPrice(sl, price.currency)} (-${price.storeLowCut}%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (price.cut > 0) {
                    Text(
                        text = "-${price.cut}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier =
                            Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                                .padding(horizontal = 5.dp, vertical = 2.dp),
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatPrice(price.current, price.currency),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color =
                            if (price.current == 0.0) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onBackground
                            },
                    )
                    if (price.cut > 0) {
                        Text(
                            text = formatPrice(price.regular, price.currency),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.35f),
                        )
                    }
                }

                if (price.url.isNotEmpty()) {
                    IconButton(
                        onClick = { runCatching { uriHandler.openUri(price.url) } },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Abrir loja",
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        // Voucher chip — below price row when available
        if (!price.voucher.isNullOrEmpty()) {
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier =
                    Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFFFAA00).copy(alpha = 0.12f))
                        .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            ) {
                Text(
                    text = "🏷 ${price.voucher}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = Color(0xFFFFAA00),
                    fontWeight = FontWeight.Bold,
                )
                IconButton(
                    onClick = { clipboard.setText(AnnotatedString(price.voucher.orEmpty())) },
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copiar cupom",
                        tint = Color(0xFFFFAA00),
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}

// ── Subscriptions Section ─────────────────────────────────────────────────────

private fun serviceColor(id: String): Color = when (id) {
    "gamepass", "xgpu" -> Color(0xFF107C10)
    "eaplay", "eaplaypro" -> Color(0xFFFF4500)
    "ubisoft" -> Color(0xFF0070D1)
    "primegaming" -> Color(0xFF00A8E0)
    else -> Color(0xFF7B61FF)
}

private fun serviceLabel(
    id: String,
    fallback: String,
): String = when (id) {
    "gamepass" -> "Game Pass"
    "xgpu" -> "Game Pass Ultimate"
    "eaplay" -> "EA Play"
    "eaplaypro" -> "EA Play Pro"
    "ubisoft" -> "Ubisoft+"
    "primegaming" -> "Prime Gaming"
    else -> fallback
}

@Composable
private fun SubscriptionsSection(subscriptions: List<GameSubscription>) {
    SectionTitle("🎮 Disponível em assinaturas")
    Spacer(Modifier.height(8.dp))
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 0.dp),
    ) {
        items(subscriptions, key = { it.id }) { sub ->
            val color = serviceColor(sub.id)
            val label = serviceLabel(sub.id, sub.name)
            Column(
                modifier =
                    Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(color.copy(alpha = 0.15f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = color,
                )
                val leavingMs = sub.leaving
                if (leavingMs != null) {
                    val dateStr =
                        Instant
                            .ofEpochMilli(leavingMs)
                            .atZone(ZoneId.systemDefault())
                            .format(DateTimeFormatter.ofPattern("dd MMM", java.util.Locale("pt", "BR")))
                    Text(
                        text = "Saindo $dateStr",
                        style = MaterialTheme.typography.labelSmall,
                        color = color.copy(alpha = 0.7f),
                    )
                }
            }
        }
    }
}

// ── Bundles Section ───────────────────────────────────────────────────────────

@Composable
private fun BundlesSection(bundles: List<GameBundle>) {
    val uriHandler = LocalUriHandler.current

    SectionTitle("📦 Em bundles ativos")
    Spacer(Modifier.height(8.dp))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        bundles.forEach { bundle ->
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .clickable(enabled = bundle.url.isNotEmpty()) {
                            runCatching { uriHandler.openUri(bundle.url) }
                        }.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = bundle.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = bundle.storeName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                        )
                        if (bundle.gameCount > 0) {
                            Text(
                                text = "· ${bundle.gameCount} jogos",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
                            )
                        }
                        val expiryMs = bundle.expiry
                        if (expiryMs != null) {
                            val dateStr =
                                Instant
                                    .ofEpochMilli(expiryMs)
                                    .atZone(ZoneId.systemDefault())
                                    .format(DateTimeFormatter.ofPattern("dd/MM", java.util.Locale("pt", "BR")))
                            Text(
                                text = "até $dateStr",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                            )
                        }
                    }
                }
                val lowestPrice = bundle.lowestTierPrice
                if (lowestPrice != null) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = formatPrice(lowestPrice),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

// ── Steam Packages Section ────────────────────────────────────────────────────

@Composable
private fun SteamPackagesSection(
    packages: List<SteamPackage>,
    isLoading: Boolean = false,
    onPackageClick: (SteamPackage) -> Unit = {},
) {
    SectionTitle("🎁 Edições e Pacotes")
    Spacer(Modifier.height(8.dp))

    if (isLoading && packages.isEmpty()) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
        ) {
            items(3) {
                Box(
                    modifier =
                        Modifier
                            .width(180.dp)
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surface),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                    )
                }
            }
        }
        return
    }

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 2.dp),
    ) {
        items(packages, key = { it.packageId }) { pkg ->
            DlcCard(
                imageUrl = pkg.headerImageUrl,
                name = pkg.name,
                currentPrice = pkg.currentPrice,
                lowestPrice = pkg.lowestPrice,
                discount = pkg.discount,
                flag = pkg.flag,
                isFree = pkg.isFree,
                onClick = { onPackageClick(pkg) },
            )
        }
    }
}

// ── DLCs Section ──────────────────────────────────────────────────────────────

@Composable
private fun DlcsSection(
    dlcs: List<GameDlc>,
    isLoading: Boolean = false,
    onDlcClick: (GameDlc) -> Unit = {},
) {
    SectionTitle("🧩 DLCs")
    Spacer(Modifier.height(8.dp))

    if (isLoading && dlcs.isEmpty()) {
        // Placeholder enquanto carrega
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
        ) {
            items(5) {
                Box(
                    modifier =
                        Modifier
                            .width(180.dp)
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surface),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                    )
                }
            }
        }
        return
    }

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 2.dp),
    ) {
        items(dlcs, key = { it.appId }) { dlc ->
            DlcCard(
                imageUrl = dlc.headerImageUrl,
                name = dlc.name,
                currentPrice = dlc.currentPrice,
                lowestPrice = dlc.lowestPrice,
                discount = dlc.discount,
                flag = dlc.flag,
                isFree = false,
                onClick = { onDlcClick(dlc) },
            )
        }
    }
}

// ── DlcCard ────────────────────────────────────────────────────────────────────

@Composable
private fun DlcCard(
    imageUrl: String?,
    name: String,
    currentPrice: Double?,
    lowestPrice: Double?,
    discount: Int,
    flag: String?,
    isFree: Boolean,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val isHot = !isFree && (flag == "N" || (currentPrice != null && lowestPrice != null && currentPrice < lowestPrice))
    val isAtl = !isFree && !isHot && (flag == "H" || (currentPrice != null && lowestPrice != null && currentPrice == lowestPrice))
    Box(
        modifier =
            Modifier
                .width(180.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(8.dp))
                .clickable { onClick() },
    ) {
        AsyncImage(
            model =
                ImageRequest
                    .Builder(context)
                    .data(imageUrl)
                    .crossfade(true)
                    .build(),
            contentDescription = name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            placeholder = androidx.compose.ui.graphics.painter
                .ColorPainter(
                    androidx.compose.ui.graphics
                        .Color(0xFF080B14),
                ),
            error = androidx.compose.ui.graphics.painter
                .ColorPainter(
                    androidx.compose.ui.graphics
                        .Color(0xFF1A1F2E),
                ),
        )
        // Gradiente escuro
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)),
                            startY = 0.3f,
                        ),
                    ),
        )
        // Desconto no canto superior direito
        if (discount > 0) {
            PriceTag(
                price = "-$discount%",
                type = PriceTagType.DISCOUNT,
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp),
            )
        }
        // Tags HOT/ATL no canto inferior esquerdo (acima do nome)
        if (isHot || isAtl) {
            Row(
                modifier =
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 6.dp, bottom = 32.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (isAtl) DealBadge(BadgeType.ATL)
                if (isHot) DealBadge(BadgeType.HOT)
            }
        }
        // Nome
        Text(
            text = name,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier =
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 6.dp, end = 6.dp, bottom = if (isFree || currentPrice != null) 18.dp else 4.dp),
        )
        // Preço
        if (isFree) {
            Text(
                text = "Grátis",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier =
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 6.dp, bottom = 4.dp),
            )
        } else {
            currentPrice?.takeIf { it > 0 }?.let { price ->
                Text(
                    text = formatPrice(price),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    modifier =
                        Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 6.dp, bottom = 4.dp),
                )
            }
        }
    }
}

// ── Helper composables ────────────────────────────────────────────────────────

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onBackground,
    )
}

// ── Helper functions ──────────────────────────────────────────────────────────

private fun formatPrice(
    amount: Double,
    currency: String = "BRL",
): String = PriceFormatter.format(amount, currency)

private fun formatReviewCount(count: Int): String = when {
    count >= 1_000_000 -> "${count / 1_000_000}M"
    count >= 1_000 -> "${count / 1_000}K"
    else -> count.toString()
}

private fun steamScoreColor(score: Int): Color = when {
    score >= 95 -> Color(0xFF00C853) // Overwhelmingly Positive
    score >= 85 -> Color(0xFF43A047) // Very Positive
    score >= 70 -> Color(0xFF8BC34A) // Mostly Positive
    score >= 40 -> Color(0xFFFFB300) // Mixed
    score >= 20 -> Color(0xFFFF7043) // Mostly Negative
    else -> Color(0xFFEF5350) // Overwhelmingly Negative
}

private fun openCriticColor(score: Int): Color = when {
    score >= 85 -> Color(0xFF00C853) // Mighty
    score >= 70 -> Color(0xFF00B0FF) // Strong
    score >= 40 -> Color(0xFFFFCA28) // Fair
    else -> Color(0xFFEF5350) // Weak
}
