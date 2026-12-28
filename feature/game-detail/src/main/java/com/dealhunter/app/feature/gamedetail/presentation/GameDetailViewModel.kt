package com.dealhunter.app.feature.gamedetail.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dealhunter.app.core.data.datastore.UserPreferencesDataStore
import com.dealhunter.app.core.domain.model.AllTimeLow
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
import com.dealhunter.app.core.domain.model.SavedGame
import com.dealhunter.app.core.domain.model.SteamAchievements
import com.dealhunter.app.core.domain.model.SteamPackage
import com.dealhunter.app.core.domain.model.SteamPlayerStats
import com.dealhunter.app.core.domain.model.SteamUserReviews
import com.dealhunter.app.core.domain.model.TwitchStreamsSummary
import com.dealhunter.app.core.domain.model.WindowLow
import com.dealhunter.app.core.domain.pricing.discountPercent
import com.dealhunter.app.core.domain.repository.GameRepository
import com.dealhunter.app.core.domain.repository.HltbLookupResult
import com.dealhunter.app.core.domain.repository.HltbRepository
import com.dealhunter.app.core.domain.repository.MyListRepository
import com.dealhunter.app.core.domain.repository.ProtonDbRepository
import com.dealhunter.app.core.domain.repository.SteamPlayersRepository
import com.dealhunter.app.core.domain.repository.TwitchRepository
import com.dealhunter.app.core.domain.util.suspendRunCatching
import com.dealhunter.app.core.network.error.toUserMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.Instant
import javax.inject.Inject
import kotlin.time.Duration.Companion.days

sealed class DlcNavEvent {
    data class InApp(
        val gameId: String,
    ) : DlcNavEvent()

    data class External(
        val url: String,
    ) : DlcNavEvent()
}

data class GameDetailUiState(
    val isLoading: Boolean = true,
    val game: Game? = null,
    val prices: List<Price> = emptyList(),
    val pricesError: Boolean = false,
    val allTimeLow: AllTimeLow? = null,
    val priceHistory: List<PriceHistory> = emptyList(),
    val screenshots: List<String> = emptyList(),
    val trailers: List<GameTrailer> = emptyList(),
    val subscriptions: List<GameSubscription> = emptyList(),
    val bundles: List<GameBundle> = emptyList(),
    val steamPackages: List<SteamPackage> = emptyList(),
    val isPackagesLoading: Boolean = false,
    val dlcs: List<GameDlc> = emptyList(),
    val isDlcsLoading: Boolean = false,
    val error: String? = null,
    val isSaved: Boolean = false,
    val isSaving: Boolean = false,
    val keyshopPrice: KeyshopPrice? = null,
    val isKeyshopLoading: Boolean = false,
    val ignoreKeyshopFromBestPrice: Boolean = false,
    val hltbTimes: HltbTimes? = null,
    val hltbLoading: Boolean = false,
    val hltbError: Boolean = false,
    val protonDbReport: ProtonDbReport? = null,
    val twitchStreams: TwitchStreamsSummary? = null,
    val steamPlayerStats: SteamPlayerStats? = null,
    val steamUserReviews: SteamUserReviews? = null,
    val steamAchievements: SteamAchievements? = null,
    val isLoadingAchievements: Boolean = false,
)

@HiltViewModel
class GameDetailViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val gameRepository: GameRepository,
        private val myListRepository: MyListRepository,
        private val userPreferences: UserPreferencesDataStore,
        private val hltbRepository: HltbRepository,
        private val protonDbRepository: ProtonDbRepository,
        private val twitchRepository: TwitchRepository,
        private val steamPlayersRepository: SteamPlayersRepository,
    ) : ViewModel() {
        // "null" literal vem de deep link malformado (dealHunter://game/null).
        // Ambos os casos são tratados como ID ausente → estado de erro em vez de crash.
        private val gameId: String = savedStateHandle
            .get<String>("gameId")
            ?.takeIf { it.isNotBlank() && it != "null" }
            ?: ""

        private val _uiState = MutableStateFlow(GameDetailUiState())
        val uiState: StateFlow<GameDetailUiState> = _uiState.asStateFlow()

        // extraBufferCapacity=1 + DROP_OLDEST: emit() nunca suspende. Se a tela estiver
        // em background (sem coletor ativo), o evento mais recente é mantido para entrega.
        private val _dlcNavEvent = MutableSharedFlow<DlcNavEvent>(
            extraBufferCapacity = 1,
            onBufferOverflow = kotlinx.coroutines.channels.BufferOverflow.DROP_OLDEST,
        )
        val dlcNavEvent: SharedFlow<DlcNavEvent> = _dlcNavEvent.asSharedFlow()

        // Job armazenado para que retry() possa cancelar a carga em andamento antes
        // de iniciar uma nova — evita N×M coroutines paralelas escrevendo no _uiState.
        private var loadAllJob: kotlinx.coroutines.Job? = null

        init {
            if (gameId.isEmpty()) {
                _uiState.update { it.copy(isLoading = false, error = "Jogo não encontrado") }
            } else {
                loadAll()
                checkIfSaved()
                observeStorePreferences()
            }
        }

        // Recarrega preços + ATL + histórico de preços quando o usuário toggla uma loja em
        // Configurações. Evita refazer chamadas pesadas (mídia, HLTB, ProtonDB, Twitch, etc.)
        // mas garante coerência completa nos dados de preço apresentados ao usuário.
        private fun observeStorePreferences() {
            viewModelScope.launch {
                userPreferences
                    .getDisabledStores()
                    .drop(1)
                    .catch { Timber.e(it, "GameDetailViewModel: erro ao observar disabledStores") }
                    .collect { reloadPriceData() }
            }
        }

        private fun reloadPriceData() {
            viewModelScope.launch {
                val pricesResult = suspendRunCatching { gameRepository.getGamePrices(gameId) }
                // Se reloadPriceData dispara durante a primeira carga (toggle de loja em Settings
                // antes de loadGameData popular `game`), `_uiState.value.game` ainda é null —
                // cair no Room garante que o Steam appdetails (regular canônico) e o publisher
                // (usado na inferência de DRM por publisher) estejam disponíveis mesmo nessa janela.
                val cachedGame = _uiState.value.game
                    ?: suspendRunCatching { gameRepository.getGameCachedOnly(gameId) }.getOrNull()
                val steamAppId = cachedGame?.steamAppId
                val atlDeferred = async {
                    suspendRunCatching { gameRepository.getAllTimeLow(gameId, steamAppId = steamAppId) }.getOrNull()
                }
                val historyDeferred = async {
                    suspendRunCatching { gameRepository.getPriceHistory(gameId) }.getOrDefault(emptyList())
                }

                val rawPrices = pricesResult.getOrDefault(emptyList())
                val publisher = cachedGame?.publisher ?: ""
                val disabledStores = suspendRunCatching { userPreferences.getDisabledStores().first() }.getOrDefault(emptySet())
                val filtered = com.dealhunter.app.core.data.util.applyPublisherInferenceToPrices(
                    prices = rawPrices,
                    publisher = publisher,
                    disabledStores = disabledStores,
                )

                val atl = atlDeferred.await()
                val history = historyDeferred.await()
                val filteredHistory = com.dealhunter.app.core.data.util.applyPublisherInferenceToHistory(
                    history = history,
                    publisher = publisher,
                    disabledStores = disabledStores,
                )
                _uiState.update {
                    it.copy(
                        prices = filtered,
                        pricesError = pricesResult.isFailure,
                        allTimeLow = enrichWindowsWithOccurrence(atl, filteredHistory, filtered),
                        priceHistory = filteredHistory,
                    )
                }
            }
        }

        fun retry() {
            loadAllJob?.cancel()
            loadAll()
        }

        fun onDlcClick(dlc: GameDlc) {
            viewModelScope.launch {
                val itadId = dlc.itadGameId
                if (itadId != null) {
                    _dlcNavEvent.emit(DlcNavEvent.InApp(itadId))
                } else {
                    _dlcNavEvent.emit(DlcNavEvent.External("https://store.steampowered.com/app/${dlc.appId}/"))
                }
            }
        }

        fun onPackageClick(pkg: SteamPackage) {
            viewModelScope.launch {
                // Usa o itadGameId resolvido; se não existe no ITAD, navega para o jogo atual (base do pacote)
                val itadId = pkg.itadGameId ?: gameId
                _dlcNavEvent.emit(DlcNavEvent.InApp(itadId))
            }
        }

        private fun checkIfSaved() {
            // Lê ignoreKeyshopFromBestPrice uma única vez — este estado só muda por ação
            // direta do usuário nesta tela (toggleIgnoreKeyshop), não por outras telas.
            viewModelScope.launch {
                val ignore =
                    suspendRunCatching {
                        userPreferences.getIgnoredKeyshopGameIds().first().contains(gameId)
                    }.getOrDefault(false)
                _uiState.update { it.copy(ignoreKeyshopFromBestPrice = ignore) }
            }
            // isSaved é observado de forma reativa — quando o usuário remove o jogo na
            // MyList e volta ao GameDetail, o botão atualiza sem precisar recriar o ViewModel.
            viewModelScope.launch {
                myListRepository
                    .getSavedGames()
                    .map { games -> games.any { it.gameId == gameId } }
                    .distinctUntilChanged()
                    .catch { Timber.e(it, "checkIfSaved flow falhou para gameId=$gameId") }
                    .collect { saved -> _uiState.update { it.copy(isSaved = saved) } }
            }
        }

        fun toggleIgnoreKeyshop() {
            val newValue = !_uiState.value.ignoreKeyshopFromBestPrice
            _uiState.update { it.copy(ignoreKeyshopFromBestPrice = newValue) }
            viewModelScope.launch {
                suspendRunCatching { userPreferences.setIgnoredKeyshopGameId(gameId, newValue) }
                // Mantém SavedGameEntity em sincronia para o card da Lista
                if (_uiState.value.isSaved) {
                    suspendRunCatching { myListRepository.updateIgnoreKeyshop(gameId, newValue) }
                }
            }
        }

        fun toggleSave() {
            if (_uiState.value.isSaving) return
            val game = _uiState.value.game ?: return
            viewModelScope.launch {
                _uiState.update { it.copy(isSaving = true) }
                try {
                    if (_uiState.value.isSaved) {
                        myListRepository.deleteGame(gameId)
                        _uiState.update { it.copy(isSaved = false, isSaving = false) }
                    } else {
                        val savedGame =
                            SavedGame(
                                id = gameId,
                                gameId = gameId,
                                title = game.title,
                                developer = game.developer,
                                description = android.text.Html
                                    .fromHtml(game.description, android.text.Html.FROM_HTML_MODE_COMPACT)
                                    .toString()
                                    .trim(),
                                coverUrl = game.coverUrl,
                                prices = _uiState.value.prices,
                                allTimeLow = _uiState.value.allTimeLow,
                                criticScore = game.criticScore,
                                criticTier = game.criticTier,
                                savedAt = Instant.now(),
                                keyshopPrice = _uiState.value.keyshopPrice?.currentPrice,
                                keyshopCurrency = _uiState.value.keyshopPrice?.currency,
                                ignoreKeyshopFromBestPrice = _uiState.value.ignoreKeyshopFromBestPrice,
                            )
                        myListRepository.saveMetadata(gameId, savedGame)
                        // Marca isSaved=true logo após o insert principal — garante que o botão
                        // reflita a realidade mesmo se as operações secundárias falharem.
                        _uiState.update { it.copy(isSaved = true) }
                        myListRepository.savePriceSnapshot(gameId, _uiState.value.prices)
                        myListRepository.markAsSaved(gameId, Instant.now())
                        _uiState.update { it.copy(isSaving = false) }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Timber.e(e, "toggleSave failed")
                    _uiState.update { it.copy(isSaving = false) }
                }
            }
        }

        private fun loadAll() {
            loadAllJob = viewModelScope.launch {
                _uiState.update {
                    it.copy(
                        isLoading = true,
                        error = null,
                        steamUserReviews = null,
                        steamAchievements = null,
                        isLoadingAchievements = false,
                        hltbTimes = null,
                        hltbError = false,
                        protonDbReport = null,
                        twitchStreams = null,
                        steamPlayerStats = null,
                        keyshopPrice = null,
                    )
                }
                try {
                    // Lookup local (Room, rápido) do steamAppId antes do paralelo — permite que
                    // getAllTimeLow já chame Steam appdetails em paralelo desde a primeira carga
                    // (sem esperar gameDeferred completar). Para jogos sem cache, fica null e o
                    // fallback de regular (ITAD prices/v3 → historylow) cobre.
                    val cachedSteamAppId = suspendRunCatching { gameRepository.getGameCachedOnly(gameId)?.steamAppId }.getOrNull()
                    // runCatching no async: uma exceção de getGame não pode cancelar o launch pai (o try/catch
                    // abaixo nunca a veria e o app cairia). getOrThrow() devolve a exceção ao catch.
                    val gameDeferred = async { suspendRunCatching { gameRepository.getGame(gameId) } }
                    val pricesDeferred = async { suspendRunCatching { gameRepository.getGamePrices(gameId) } }
                    val atlDeferred = async {
                        suspendRunCatching { gameRepository.getAllTimeLow(gameId, steamAppId = cachedSteamAppId) }.getOrNull()
                    }
                    val historyDeferred = async { suspendRunCatching { gameRepository.getPriceHistory(gameId) }.getOrDefault(emptyList()) }
                    val subsDeferred = async { suspendRunCatching { gameRepository.getSubscriptions(gameId) }.getOrDefault(emptyList()) }
                    val bundlesDeferred = async { suspendRunCatching { gameRepository.getBundles(gameId) }.getOrDefault(emptyList()) }

                    val game = gameDeferred.await().getOrThrow()
                    val pricesResult = pricesDeferred.await()
                    val atl = atlDeferred.await()
                    val history = historyDeferred.await()
                    val subs = subsDeferred.await()
                    val bundles = bundlesDeferred.await()

                    val rawPrices = pricesResult.getOrDefault(emptyList())
                    val disabledStores = suspendRunCatching { userPreferences.getDisabledStores().first() }.getOrDefault(emptySet())
                    val publisher = game?.publisher ?: ""
                    val filteredPrices = com.dealhunter.app.core.data.util.applyPublisherInferenceToPrices(
                        prices = rawPrices,
                        publisher = publisher,
                        disabledStores = disabledStores,
                    )
                    val filteredHistory = com.dealhunter.app.core.data.util.applyPublisherInferenceToHistory(
                        history = history,
                        publisher = publisher,
                        disabledStores = disabledStores,
                    )

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            game = game,
                            prices = filteredPrices,
                            pricesError = pricesResult.isFailure,
                            allTimeLow = enrichWindowsWithOccurrence(atl, filteredHistory, filteredPrices),
                            priceHistory = filteredHistory,
                            subscriptions = subs,
                            bundles = bundles,
                        )
                    }

                    // Load screenshots, packages, DLCs e keyshop price após dados principais (não bloqueantes)
                    if (game != null) {
                        loadMedia(game)
                        loadPackages()
                        loadDlcs()
                        loadHltbTimes(game)
                        loadProtonDbReport(game)
                        loadSteamPlayerStats(game)
                        loadTwitchStreams(game)
                        game.steamAppId?.let {
                            loadKeyshopPrice(it)
                            loadSteamUserReviews(it)
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Timber.e(e, "GameDetail load failed for id=$gameId")
                    _uiState.update { it.copy(isLoading = false, error = e.toUserMessage()) }
                }
            }
        }

        private fun loadHltbTimes(game: Game) {
            viewModelScope.launch {
                val enabled = suspendRunCatching { userPreferences.getHltbEnabled().first() }.getOrDefault(false)
                if (!enabled || game.title.isBlank()) return@launch
                _uiState.update { it.copy(hltbLoading = true, hltbError = false) }
                val result = suspendRunCatching { hltbRepository.getTimesResult(game.title) }
                    .getOrElse { HltbLookupResult.Error }
                _uiState.update {
                    when (result) {
                        is HltbLookupResult.Found ->
                            it.copy(hltbLoading = false, hltbTimes = result.times)
                        is HltbLookupResult.NoMatch ->
                            it.copy(hltbLoading = false)
                        is HltbLookupResult.Error ->
                            it.copy(hltbLoading = false, hltbError = true)
                    }
                }
            }
        }

        private fun loadProtonDbReport(game: Game) {
            viewModelScope.launch {
                val appId = game.steamAppId ?: return@launch
                val enabled = suspendRunCatching { userPreferences.getProtonDbEnabled().first() }.getOrDefault(true)
                if (!enabled) return@launch
                val report = suspendRunCatching { protonDbRepository.getReport(appId) }.getOrNull()
                if (report != null) {
                    _uiState.update { it.copy(protonDbReport = report) }
                }
            }
        }

        private fun loadSteamPlayerStats(game: Game) {
            viewModelScope.launch {
                val appId = game.steamAppId ?: return@launch
                val enabled = suspendRunCatching { userPreferences.getSteamPlayersEnabled().first() }.getOrDefault(true)
                if (!enabled) return@launch
                val stats = suspendRunCatching { steamPlayersRepository.getStats(appId) }.getOrNull()
                if (stats != null) {
                    _uiState.update { it.copy(steamPlayerStats = stats) }
                }
            }
        }

        private fun loadSteamUserReviews(steamAppId: Int) {
            viewModelScope.launch {
                val reviews = suspendRunCatching { gameRepository.getSteamUserReviews(steamAppId) }.getOrNull()
                if (reviews != null) {
                    _uiState.update { it.copy(steamUserReviews = reviews) }
                }
            }
        }

        fun loadSteamAchievements() {
            val steamAppId = _uiState.value.game?.steamAppId ?: return
            if (_uiState.value.steamAchievements != null || _uiState.value.isLoadingAchievements) return
            viewModelScope.launch {
                _uiState.update { it.copy(isLoadingAchievements = true) }
                val achievements = suspendRunCatching { gameRepository.getSteamAchievements(steamAppId) }.getOrNull()
                _uiState.update { it.copy(steamAchievements = achievements, isLoadingAchievements = false) }
            }
        }

        private fun loadTwitchStreams(game: Game) {
            viewModelScope.launch {
                if (game.title.isBlank()) return@launch
                val enabled = suspendRunCatching { userPreferences.getTwitchStreamsEnabled().first() }.getOrDefault(true)
                if (!enabled) return@launch
                val summary = suspendRunCatching { twitchRepository.getStreamsSummary(game.title) }.getOrNull()
                if (summary != null) {
                    _uiState.update { it.copy(twitchStreams = summary) }
                }
            }
        }

        private fun loadMedia(game: Game) {
            viewModelScope.launch {
                // Cache válido somente quando trailers já foram buscados, OU quando não há
                // steamAppId (sem Steam não há trailers; RAWG fornece só screenshots).
                // Se há steamAppId mas nenhum trailer no cache → re-busca no Steam para obter
                // screenshots + trailers em conjunto (evita ficar preso com cache antigo de RAWG).
                val cacheUsable = game.trailers.isNotEmpty() ||
                    (game.steamAppId == null && game.screenshotUrls.isNotEmpty())
                if (cacheUsable) {
                    _uiState.update { it.copy(screenshots = game.screenshotUrls, trailers = game.trailers) }
                    return@launch
                }
                val media = suspendRunCatching {
                    gameRepository.getGameMedia(gameId, game.title, game.steamAppId)
                }.getOrNull()
                if (media != null) {
                    _uiState.update { it.copy(screenshots = media.screenshots, trailers = media.trailers) }
                }
                // getGameMedia ou getGame podem ter salvo campos no DB que ainda não estão
                // refletidos no objeto em memória — re-lê para atualizar releaseDate, shortDescription e description.
                val needsEnrichment = game.releaseDate == null ||
                    _uiState.value.game
                        ?.shortDescription
                        .isNullOrEmpty() ||
                    _uiState.value.game
                        ?.description
                        .isNullOrEmpty()
                if (needsEnrichment) {
                    val enriched = suspendRunCatching { gameRepository.getGameCachedOnly(gameId) }.getOrNull()
                    if (enriched != null) {
                        _uiState.update { state ->
                            state.copy(
                                game = state.game?.copy(
                                    releaseDate = state.game.releaseDate ?: enriched.releaseDate,
                                    shortDescription = state.game.shortDescription.ifEmpty { enriched.shortDescription },
                                    description = state.game.description.ifEmpty { enriched.description },
                                ),
                            )
                        }
                    }
                }
            }
        }

        private fun loadPackages() {
            viewModelScope.launch {
                _uiState.update { it.copy(isPackagesLoading = true) }
                val packages = suspendRunCatching { gameRepository.getSteamPackages(gameId) }.getOrDefault(emptyList())
                _uiState.update { it.copy(steamPackages = packages, isPackagesLoading = false) }
            }
        }

        private fun loadDlcs() {
            viewModelScope.launch {
                _uiState.update { it.copy(isDlcsLoading = true) }
                val dlcs = suspendRunCatching { gameRepository.getDlcs(gameId) }.getOrDefault(emptyList())
                _uiState.update { it.copy(dlcs = dlcs, isDlcsLoading = false) }
            }
        }

        // Monta o AllTimeLow das 3 linhas (Todos os tempos / Último ano / Últimos 3 meses) a
        // partir do `priceHistory` filtrado por lojas permitidas. `minByOrNull` na lista
        // cronológica decrescente da API ITAD → última ocorrência do menor preço, consistente
        // entre as 3 janelas.
        //
        // Piso pela oferta atual: keyshops (ex.: PlanetPlay) historizam na ITAD em USD — que o
        // filtro de moeda descarta — mas precificam o deal vigente já convertido em BRL. Sem este
        // piso, o histórico-BRL pode ficar ACIMA da melhor oferta atual (um "mínimo histórico"
        // maior que o preço de hoje). A oferta atual já vem em BRL e filtrada por lojas permitidas;
        // é uma observação válida de "hoje", dentro das 3 janelas, então entra como candidata e
        // garante ATL ≤ melhor oferta.
        //
        // O `atl` placeholder do repo só contribui com `regularPrice` (cut% uniforme vs Steam
        // Store / ITAD prices/v3). Sem histórico nas lojas permitidas, retorna null → card
        // escondido (não fabrica um ATL só com a oferta atual).
        private fun enrichWindowsWithOccurrence(
            atl: AllTimeLow?,
            history: List<com.dealhunter.app.core.domain.model.PriceHistory>,
            prices: List<Price>,
        ): AllTimeLow? {
            if (atl == null) return null
            val historyAllTime = minInWindow(history, cutoff = 0L) ?: return null
            val now = System.currentTimeMillis()
            val cutoff3m = now - 90.days.inWholeMilliseconds
            val cutoff1y = now - 365.days.inWholeMilliseconds
            val currentOffer = prices
                .filter { it.current > 0.0 }
                .minByOrNull { it.current }
                ?.let { WindowLow(price = it.current, date = now, storeName = it.storeName) }
            val allTimeWin = lowerOf(historyAllTime, currentOffer) ?: historyAllTime
            val regular = atl.regularPrice
            val cut = if (regular != null && regular > 0.0 && allTimeWin.price < regular) {
                discountPercent(allTimeWin.price, regular)
            } else {
                0
            }
            return AllTimeLow(
                price = allTimeWin.price,
                date = allTimeWin.date ?: 0L,
                storeName = allTimeWin.storeName.orEmpty(),
                cut = cut,
                last1YearLow = lowerOf(minInWindow(history, cutoff1y), currentOffer),
                last3MonthsLow = lowerOf(minInWindow(history, cutoff3m), currentOffer),
                regularPrice = regular,
            )
        }

        // Menor preço entre dois WindowLow (qualquer um pode ser null). Empate mantém `a`
        // (ocorrência histórica) sobre `b` (oferta atual) — preserva a data/loja real do histórico.
        private fun lowerOf(
            a: WindowLow?,
            b: WindowLow?,
        ): WindowLow? {
            if (a == null) return b
            if (b == null) return a
            return if (b.price < a.price) b else a
        }

        private fun minInWindow(
            history: List<com.dealhunter.app.core.domain.model.PriceHistory>,
            cutoff: Long,
        ): WindowLow? {
            val min = history
                .asSequence()
                .filter { it.date >= cutoff }
                .minByOrNull { it.price }
                ?: return null
            return WindowLow(price = min.price, date = min.date, storeName = min.storeName)
        }

        private fun loadKeyshopPrice(steamAppId: Int) {
            viewModelScope.launch {
                val keyshopEnabled = suspendRunCatching { userPreferences.getKeyshopEnabled().first() }.getOrDefault(true)
                if (!keyshopEnabled) {
                    _uiState.update { it.copy(isKeyshopLoading = false) }
                    return@launch
                }
                _uiState.update { it.copy(isKeyshopLoading = true) }
                val price = suspendRunCatching { gameRepository.getKeyshopPrice(steamAppId) }.getOrNull()
                _uiState.update { it.copy(keyshopPrice = price, isKeyshopLoading = false) }
                // Se o jogo estiver salvo, atualiza o preço de keyshop armazenado para o card na lista
                if (_uiState.value.isSaved) {
                    suspendRunCatching {
                        myListRepository.updateKeyshopPrice(gameId, price?.currentPrice, price?.currency)
                    }
                }
            }
        }
    }
