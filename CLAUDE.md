# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Build & Commands

```bash
# Build debug APK
./gradlew assembleDebug

# Install on connected device/emulator
./gradlew installDebug

# Run unit tests
./gradlew test

# Run instrumentation tests
./gradlew connectedAndroidTest

# Run lint (Detekt)
./gradlew detekt

# Run KtLint formatter
./gradlew ktlintFormat

# Check KtLint without fixing
./gradlew ktlintCheck

# Build release APK
./gradlew assembleRelease
```

## Build debug × release

O build **debug** tem `applicationIdSuffix ".debug"` (package `com.dealhunter.app.debug`) e usa a chave debug padrão do Android; só o **release** usa a keystore do projeto (`local.properties`). Os dois convivem no mesmo aparelho, com dados separados. A preferência `allow_mature_content` (ligada por padrão) controla o cookie de age gate da Steam (`SteamAgeGateInterceptor`).

## Version Bump — Checklist

Ao trocar a versão do app, atualizar `versionCode` e `versionName` em **`app/build.gradle.kts`**. A tela Configurações lê a versão em runtime (`PackageManager`), então não há mais string hardcoded para editar.

Depois commitar com `chore(release): bump versão para X.Y.Z` e `docs: atualizar documentação para vX.Y.Z`.

## Architecture

Multi-module Clean Architecture Android app (Jetpack Compose + Hilt). Dependency direction: `feature → core/domain ← core/data`, `feature → core/ui`.

### Module Structure

| Module | Responsibility |
|---|---|
| `app/` | Entry point, NavHost, MainActivity, BottomNavBar, global theme |
| `core/domain/` | Pure Kotlin: domain models, repository interfaces — no Android deps |
| `core/data/` | Room DB, DataStore, repository implementations, Hilt modules |
| `core/network/` | Retrofit services (10 APIs), DTOs, interceptors, NetworkModule |
| `core/ui/` | Design system: theme, colors, typography, reusable Compose components |
| `core/notifications/` | AlarmManager scheduler, PriceAlertWorker + PriceAlertRunner, BootReceiver, status da verificação |
| `feature/home` | Home screen with trending deals and popular games |
| `feature/search` | Game search with persisted history |
| `feature/deals` | Paginated deals feed with filters |
| `feature/game-detail` | Full detail: prices/stores, ATL, price history, DLCs, packages, bundles, subscriptions, media, avaliações Steam (global + pt-BR), short description, "Sobre o jogo" com HTML parseado (texto + imagens + vídeos ExoPlayer), requisitos do sistema, zoom em imagens e capa, Steam categories (chips `AssistChip` com ícones Material em seção colapsável, filtro automático de acessibilidade por ID e palavras-chave), conquistas Steam (botão → ModalBottomSheet com lista completa incluindo descrições ocultas, ícones e % de desbloqueio via `IPlayerService/GetGameAchievements/v1/` sem API key) |
| `feature/my-list` | Saved games with offline price snapshot |
| `feature/free-games` | Epic Free Games + FreeToGame + GamerPower aggregation |
| `feature/settings` | API key management, notification config, user preferences |
| `feature/media-viewer` | Fullscreen screenshots + ExoPlayer trailer viewer; `MediaViewerViewModel` carrega trailers+screenshots via `getGameCachedOnly` com fallback para `getGameMedia`; DASH h264 (ExoPlayer + media3-exoplayer-dash), zoom/pan em imagens (até 5×), fullscreen em landscape |

## Key Patterns

### Navigation
Compose Navigation with sealed `Screen` class in `app/src/main/java/.../navigation/Screen.kt`. Bottom nav: Home, Search, Deals, MyList, FreeGames. Deep link base: `dealHunter://`. Routes: `home`, `search`, `deals`, `my-list`, `free-games`, `game/{gameId}`, `game/{gameId}/media/{mediaIndex}`, `events`, `settings`. Deep links aceitam `dealHunter://` e `dealhunter://` (`deepLinksFor` em `NavGraph.kt`).

### Feature Structure
Each feature: `presentation/[FeatureName]Screen.kt` + `[FeatureName]ViewModel.kt` + `components/`. ViewModels use `@HiltViewModel` + `StateFlow<UiState>` collected with `collectAsState()`. Navigation events use `SharedFlow` for one-shot actions.

### API Layer
11 Retrofit clients, each with dedicated `@Named` OkHttp client + interceptors. All use Kotlinx Serialization (`ignoreUnknownKeys = true`, `isLenient = true`, `coerceInputValues = true`). All clients have explicit timeouts: connect 10 s, read/write 15 s, call 30 s.

**`HltbEndpointResolver`** — não é um cliente Retrofit. Usa `OkHttpClient` diretamente para descobrir o path do endpoint do HowLongToBeat (`api/s/`, `api/find/`, etc.) parseando os chunks JS do Next.js em `howlongtobeat.com`. Cache em memória + Mutex; `invalidate()` chamado em resposta 403. Fallback: `api/s/`.

| Service | Base URL | Interceptors | Purpose |
|---|---|---|---|
| `ItadApiService` | `https://api.isthereanydeal.com/` | `ApiKeyInterceptor`, `RateLimitInterceptor` | Prices, deals, history, bundles, subscriptions |
| `RawgApiService` | `https://api.rawg.io/api/` | logging | Game metadata, screenshots |
| `IgdbApiService` | `https://api.igdb.com/v4/` | `IgdbAuthInterceptor`, `IgdbTokenAuthenticator` | Trailers/videos |
| `SteamApiService` | `https://api.steampowered.com/` | logging | Player data; `IPlayerService/GetGameAchievements/v1/` (conquistas sem key, inclui ocultas); `GetGlobalAchievementPercentagesForApp/v0001/` (percentagens sem key) |
| `SteamStoreApiService` | `https://store.steampowered.com/` | `RateLimitInterceptor`, age-bypass cookie interceptor (`birthtime`, `wants_mature_content`) | DLCs, packages/editions, frontpage HTML (sale banner), store page HTML para trailers DASH/HLS via `gamehighlight_desktopcarousel[data-props]`, `short_description` e `detailed_description` via `api/appdetails` (`l=brazilian`), avaliações via `appreviews/{appId}` (`purchase_type=steam`, `filter_offtopic_activity=1`) |
| `OpenCriticApiService` | `https://api.opencritic.com/api/` | logging | Critic scores |
| `EpicFreeGamesApiService` | `https://store-site-backend-static.ak.epicgames.com/` | logging | Epic free games |
| `FreeToGameApiService` | `https://www.freetogame.com/api/` | logging | F2P games |
| `GamerPowerApiService` | `https://www.gamerpower.com/api/` | logging | Giveaways |
| `GgDealsApiService` | `https://gg.deals/api/` | `GgDealsApiKeyInterceptor` | Keyshop prices for games/DLCs (optional) |
| `TwitchOAuthApiService` | `https://id.twitch.tv/` | logging | Token refresh (OAuth Client Credentials) |

### Screen Orientation
`MainActivity.onCreate` seta `requestedOrientation = PORTRAIT` — bloqueia portrait em todas as telas do app. `MediaViewerScreen` desbloqueia para `UNSPECIFIED` via `DisposableEffect(Unit)` ao entrar e rebloqueia ao sair. `android:configChanges="orientation|screenSize|screenLayout|keyboardHidden|smallestScreenSize"` na MainActivity evita recriação da Activity na rotação (ExoPlayer sobrevive). Em landscape no MediaViewer, barras do sistema são escondidas via `WindowInsetsControllerCompat` e a `BottomNavBar` é ocultada pelo Scaffold (detectado via `currentBackStackEntry.destination.route`).

### Domain Models relevantes
- `GameTrailer(name, thumbnailUrl, mp4Url)` `@Immutable` — trailer do jogo. `mp4Url` contém DASH h264 manifest (`.mpd`) da CDN Steam (`video.akamai.steamstatic.com`). Persistido como JSON em `GameEntity.trailers`.
- `SteamPlayerStats(playersNow, peak24h, peak30d, peakAllTime)` — jogadores online + picos. `peakAllTime` = máximo histórico da série completa do SteamCharts.
- `SteamUserReviews(globalReviewScore, globalPositivePercent, globalTotal, ptBrReviewScore?, ptBrPositivePercent?, ptBrTotal?)` — avaliações Steam via `store.steampowered.com/appreviews/{appId}`. Carregado assincronamente no `GameDetailViewModel` como dado efêmero (não persistido no Room). `globalReviewScore` e `ptBrReviewScore` seguem escala Steam 1-9 (1=Extremamente Negativas … 9=Extremamente Positivas). Parâmetros: `purchase_type=steam`, `language=all` (global) / `language=brazilian` (pt-BR), `filter_offtopic_activity=1`.
- `BestOffer(currentPrice, regularPrice?, currency, storeName, url, cut, isHistoricalLow)` — melhor oferta unificada (loja oficial ITAD **ou** keyshop). Calculado por `resolveBestOffer()` em `core/ui/util/BestOfferResolver.kt`. Keyshop vence quando não ignorado, mesma moeda e `keyshopPrice.currentPrice < cheapest.current`. Usado no `BestOfferCard` e no botão de compartilhar — fonte única de verdade.
- `Game.shortDescription: String` — tagline curto da página Steam (`short_description` do `appdetails`, `l=brazilian`). Exibido acima das tags de gênero. `Game.description: String` — HTML cru do `detailed_description`. Parseado por `parseDescriptionBlocks()` em blocos `DescriptionBlock.Text` / `DescriptionBlock.Image`; imagens abrem overlay fullscreen com zoom/pan (`ZoomableDescriptionImage`).

### ITAD API Key Facts
- ITAD uses UUIDs as game IDs (not Steam App IDs)
- Steam shop ID in ITAD = **61**. To resolve Steam IDs to ITAD UUIDs: `POST lookup/id/shop/61/v1` with body `["sub/123", "app/456"]`
- `GET games/overview/v2` returns `{"prices": [...], "bundles": [...]}` — a wrapper object, NOT a list
- Deal flags: `"N"` = new historical low (HOT), `"H"` = historical low (ATL), `"S"` = store low

### API Keys Storage
Stored in `EncryptedSharedPreferences` (AES-256-GCM) via `ApiKeyDataStore`. Keys: `itad_key` (required), `rawg_key`, `igdb_client_id`, `igdb_client_secret`, `igdb_token`, `gg_deals_key` (optional — enables keyshop prices). `steam_key` foi removida — conquistas agora usam endpoint público sem autenticação. Exposed as `MutableStateFlow` for reactive UI. **Warmup pattern**: `warmup()` is called in `DealHunterApp.onCreate()` before any network request — it loads keys from disk into the in-memory StateFlows on `Dispatchers.IO`; interceptors have a fallback that reads from `prefs` directly if called before warmup completes. Corruption recovery: delete + recreate; fallback to plain SharedPreferences. Interface: `ApiKeyProvider` in `core/network/` (includes `getXxxSync()` methods for use in OkHttp interceptors); impl: `ApiKeyProviderImpl` in `core/data/`.

### Error Handling Patterns
- **Em código que suspende, nunca `runCatching { }` puro**: ele engole `CancellationException`. Use `suspendRunCatching { }` (`core/domain/util/SuspendRunCatching.kt`), ou `catch (e: CancellationException) { throw e }` antes de `catch (e: Exception)`. O detekt barra `catch` genérico novo (`TooGenericExceptionCaught`; os antigos estão nos baselines).
- Main data (game info, prices): `try/catch` → fallback to Room cache on failure
- Secondary enrichment calls (subscriptions, bundles, DLCs): `suspendRunCatching { }.getOrDefault(emptyList())`
- Background Worker: entire `doWork()` wrapped in `suspendRunCatching` → `Result.retry()` on failure
- Erros e avisos vão para o `Timber`; em release, `LogBuffer.Tree` guarda os últimos 200 W/E (chaves redigidas) e o log de crash os anexa (ver "Diagnóstico")

### Deal Tags Logic
```kotlin
val isHot = flag == "N" || (currentPrice != null && lowestPrice != null && currentPrice < lowestPrice)
val isAtl = !isHot && (flag == "H" || (currentPrice != null && lowestPrice != null && currentPrice == lowestPrice))
```

### Share Offer & BestOffer

`BestOffer` é o modelo unificado de "melhor oferta" em `core/ui/util/BestOfferResolver.kt`:
- `resolveBestOffer(prices, keyshopPrice, ignoreKeyshopFromBestPrice, allTimeLow): BestOffer?` — escolhe entre keyshop e loja oficial considerando compatibilidade de moeda e `ignoreKeyshopFromBestPrice`.
- `ShareUtil.shareGameDeal(context, game, offer)` recebe `BestOffer` e compartilha via `ShareCompat.IntentBuilder`. Formato: `🎮 *Título* por R$X na Loja (-Y%)` + linha De/Por + linha `🔥 Menor preço histórico` se `offer.isHistoricalLow`.
- `BestOfferCard` e o botão de compartilhar usam ambos `resolveBestOffer()` — fonte única de verdade para a melhor oferta, evitando dessincronia entre o card exibido e o texto compartilhado.

### Game Detail — Steam Enrichments

Campos populados via `api/appdetails` (`l=brazilian`), buscados em `getGame()` mesmo em cache hit quando vazios:
- **`shortDescription`**: `short_description` — exibido acima das tags de gênero.
- **`description`** (HTML cru): `detailed_description` — parseado por `parseDescriptionBlocks()` em `GameDetailScreen` em blocos `DescriptionBlock.Text` / `DescriptionBlock.Image` / `DescriptionBlock.Video`. Imagens clicáveis (zoom); vídeos (`<video>` tags com MP4 da CDN Steam) reproduzidos inline com ExoPlayer (auto-play, muted, loop). Toque em imagem ou capa abre `DescriptionImageOverlay` com `ZoomableDescriptionImage` (zoom/pan até 5×). "Mostrar menos" usa `BringIntoViewRequester` para rolar ao topo da seção.
- **`minimumRequirements` / `recommendedRequirements`**: `pc_requirements.minimum` / `.recommended` do `api/appdetails` — strippados de HTML antes de salvar (só texto). Exibidos em `SystemRequirementsSection` colapsável abaixo de "Sobre o jogo". `pc_requirements` usa `JsonElement?` porque a Steam retorna `[]` quando não há requisitos.
- **`steamCategories`**: `categories[]{id,description}` do `api/appdetails` (`l=brazilian`). Persistido como JSON em `GameEntity.steamCategories`. Renderizado em `FlowRow` de `AssistChip` (com ícones Material mapeados por ID) logo abaixo dos chips de gênero. Componente: `CategoryChip` em `feature/game-detail/.../components/CategoryChip.kt`.
- **Conquistas** (`achievementsHighlight`): `achievements{total, highlighted[]}` do `api/appdetails`. Persistido em `achievementsTotal`+`achievementsHighlighted` na `GameEntity`. Botão "Conquistas (N)" abre `ModalBottomSheet` (`AchievementsBottomSheet`). Lista completa carregada de forma lazy via `IPlayerService/GetGameAchievements/v1/` (**sem API key** — inclui descrições de conquistas ocultas, nome PT-BR, ícone via `steamcdn-a.akamaihd.net`, % de desbloqueio global, ordenadas por % decrescente) → `GameRepository.getSteamAchievements()` → `GameDetailViewModel.loadSteamAchievements()`. Fallback: exibe até 10 destaques do `appdetails.achievements.highlighted` com nota se a requisição falhar.

Avaliações Steam (`SteamUserReviews`) são efêmeras — não persistidas no Room, buscadas em paralelo via `getSteamUserReviews(steamAppId)`:
- 2 chamadas paralelas: `language=all` (global) e `language=brazilian` (pt-BR).
- `purchase_type=steam` — exclui chaves de terceiros (padrão da página Steam). `filter_offtopic_activity=1` — exclui review bombs.
- Label derivado do `review_score` (1-9 da Steam), não de faixas de percentual: garante match com o label exibido na própria Steam.

### Pagination
Three `PagingSource` implementations (no `RemoteMediator`):
- `DealsPagingSource` — offset-based, 8 consecutive empty pages to stop. When a specific store filter is active, calls `filterToStoreLeader()` which fetches all prices via `games/prices/v3` and keeps only deals where the selected store has the lowest price (including keyshop comparison). Respects `DealsFilter.disabledStores`.
- `PopularDealsPagingSource` — fetches popular games in batches of 50, cross-references prices. Already implements "store-leader" logic natively: finds cheapest deal across all enabled stores and only includes the game if it's from the selected store. Respects `DealsFilter.disabledStores`.
- `GameSearchPagingSource` — single page only (ITAD search is not paginated)

### Store Filter
Platform filtering is controlled by `disabledStores: Set<String>` (DataStore key `"disabled_stores"`). Default: empty set = all stores visible (opt-out model). Store keys: `"epic"`, `"gog"`, `"ubisoft"`, `"ea"`, `"blizzard"`, `"microsoft"`. Utility functions in `core/data/util/StoreFilterUtil.kt`:
- `isShopAllowed(shopName, drmName, disabledStores)` — matches by DRM type first, then store name; used in PagingSources and PriceAlertWorker
- `isStoreNameAllowed(storeName, disabledStores)` — name-only variant for store selectors (FilterBottomSheet, getStores())
- `ExcludedStoreKeys` — constants + `ALL` list for UI rendering

## Database

**Room 2.6.1**, SQLite, `dealhunter.db`, version **23**, `exportSchema = true` (schemas em `core/data/schemas/`). FK constraints habilitados via `PRAGMA foreign_keys=ON` em `RoomDatabase.Callback.onOpen`.

| Entity/Table | Key Fields | Purpose |
|---|---|---|
| `GameEntity` / `games` | `id` (ITAD UUID), `steamAppId`, `releaseDate` (epoch millis), `shortDescription` (Steam tagline), `description` (HTML cru do `detailed_description`), `minimumRequirements`, `recommendedRequirements` (texto limpo de `pc_requirements`), `steamScore` (Int?), `steamText` (String?), `steamReviewCount` (Int?), `steamCategories` (JSON List\<SteamCategoryJson\>), `achievementsTotal` (Int), `achievementsHighlighted` (JSON List\<AchievementHighlightedJson\>), `screenshotUrls` (JSON), `trailers` (JSON List\<GameTrailer\>), `cachedAt` | Game metadata cache (TTL 24h). `trailerUrls` obsoleto mantido para compat. de schema. |
| `SavedGameEntity` / `saved_games` | `gameId`, `prices` (JSON snapshot), `savedAt`, `keyshopPrice`, `keyshopCurrency`, `ignoreKeyshopFromBestPrice` | Personal list with offline prices + keyshop data |
| `AlertLogEntity` / `alert_log` | `gameId`, `sentAt` | Alert dedup log (22h window) |
| `PriceAlertEntity` / `price_alerts` | `gameId` (PK), `alertType`, `threshold` | Per-game alert configuration |
| `HltbCacheEntity` / `hltb_cache` | `gameTitle` (PK), `cachedAt` | HowLongToBeat times cache (TTL 7d) |
| `EventCalendarCacheEntity` / `event_calendar_cache` | `eventId` (PK), `startDate`, `endDate` | Sale calendar cache (remote JSON TTL 24h) |

TypeConverters: JSON serialization for list/object fields using kotlinx.serialization. Migrations: `1-3 → fallbackToDestructiveMigration`, `4→5` add keyshop columns, `5→6` add ignoreKeyshop, `6→7` add hltb_cache, `7→8` add event_calendar_cache, `8→9` recreate deals with FK CASCADE, `9→10` add releaseDate to games, `10→11` force cachedAt=0 (global refetch for releaseDate), `11→12` expire partial game entities (developer=''), `12→13` add trailers column to games, `13→14` clear screenshotUrls+trailers for Steam games (fix l=english media fetch), `14→15` add shortDescription, `15→16` clear shortDescription (fix language=brazilian), `16→17` add steamScore/steamText/steamReviewCount + force cachedAt=0, `17→18` clear description (re-fetch as raw HTML for image rendering), `18→19` clear description for Steam games (fix fetchSteamMedia stripping HTML), `19→20` add minimumRequirements/recommendedRequirements + force cachedAt=0 for Steam games, `20→21` add steamCategories/achievementsTotal/achievementsHighlighted + force cachedAt=0 for Steam games, `21→22` add `saved_games.keyshopUpdatedAt` (hora da última consulta do preço keyshop), `22→23` `DROP TABLE` de `deals`, `wishlist`, `search_history` e `price_history` (sem leitura nem escrita). Teste de cada migração em `MigrationChainTest`.

## Notifications (Background Price Alerts)

Architecture: **AlarmManager + WorkManager** (no FCM for price alerts).

- `PriceAlertScheduler` — schedules exact alarms via `AlarmManager.setExactAndAllowWhileIdle()` (falls back to `USE_EXACT_ALARM` / `SCHEDULE_EXACT_ALARM`); `BackoffPolicy.EXPONENTIAL` 5 min on retry; worker is `setExpedited`
- `PriceAlertAlarmReceiver` — BroadcastReceiver: uses `goAsync()` + `CoroutineScope(IO)` to enqueue Worker and reschedule next alarm without blocking main thread
- `PriceAlertWorker` — `@HiltWorker CoroutineWorker`: calls `setForeground(getForegroundInfo())` at start for Android 14+ compatibility; checks prices in batches of 200, 22h dedup window, cap of 5 retry attempts; respects `disabledStores` user preference via `isShopAllowed()`
- `PriceAlertRunner` — lógica da verificação sem dependência de Android (testável na JVM): consulta ITAD para todos os jogos com alerta (todas as lojas; o filtro de lojas vale só para o disparo), atualiza o keyshop via GG.deals (só vale se consultado nas últimas 24h), deduplica **por ciclo agendado** (renotifica se o preço cair abaixo do último aviso) e grava o `alert_log` antes de notificar. Devolve `RunReport` (lotes, falhas, jogos verificados, alertas)
- `AlertRunRecorder` / `AlertRunStatusStore` — gravam o resultado de cada execução (OK, parcial n/m, falha com motivo); `AlertRunHealth` decide o catch-up (ciclo perdido há mais de 2h roda na abertura, no boot e na atualização) e o destaque na tela
- Não há mais serviço foreground próprio: o worker tenta `setForeground` e segue sem ele se o sistema recusar
- `BootReceiver` — uses `goAsync()`; reschedules alarms after `BOOT_COMPLETED`, `TIMEZONE_CHANGED`, `TIME_SET`, and `MY_PACKAGE_REPLACED` (app update clears AlarmManager)
- `NextRunCalculator` — computes delay strictly in the future (target > now; never returns negative delay)
- `IgdbTokenAuthenticator` — OkHttp `Authenticator`; on 401 renews Twitch token via `TwitchOAuthApiService`; uses `AtomicBoolean` CAS so only one thread fetches at a time (others return immediately with current token)

DataStore keys: `user_preferences` (deals_view_mode, my_list_view_mode, my_list_sort_field, my_list_sort_direction, keyshop_enabled, ignored_keyshop_game_ids, hltb_enabled, protondb_enabled, twitch_streams_enabled, steam_players_enabled, **disabled_stores** — `Set<String>` de lojas desativadas pelo usuário), `dealhunter_api_keys` (encrypted), `notification_config` (horário/modo/dia da verificação; chaves antigas de e-mail/WhatsApp são apagadas no start), `price_alert_config` (global alert).

## Tech Stack Versions

- Kotlin 2.0.21, KSP 2.0.21-1.0.28, AGP 8.13.2
- Compose BOM 2024.12.01, Material3, Navigation Compose 2.8.5
- Hilt 2.52, Room 2.6.1, DataStore 1.1.2
- Retrofit 2.11.0, OkHttp 4.12.0, Kotlinx Serialization 1.7.3
- Paging 3.3.4, Coroutines 1.9.0
- Coil 3.0.4, Media3 1.5.1 (ExoPlayer)
- WorkManager 2.10.0, Security Crypto 1.1.0-alpha06
- minSdk 26 (Android 8.0), targetSdk 35, compileSdk 35, JVM target 11

## Tema

O app é **só escuro** (fundo `#080B14`); não existe tema claro. Cores dinâmicas (Material You) trocam apenas o destaque (`primary`/`secondary`/`tertiary`), nunca fundo, superfícies ou texto. Textos secundários: `onBackground` α ≥ 0,55, `onSurface` α ≥ 0,6, `onSurfaceVariant` sem alpha — `ContrastTest` (core:ui) valida o contraste WCAG AA dos tokens. Strings novas vão para `strings.xml` do módulo (as antigas ainda estão no código).

## Backup e diagnóstico

- **Backup:** Configurações → "Backup dos seus dados" (`BackupCard`) usa `UserDataBackupRepository` (core/domain) / `UserDataBackupRepositoryImpl` + `UserDataBackupCodec` (core/data/backup): JSON `{"app":"gamehunter","version":1,...}` com Minha Lista, notas, tags e alertas; sem preços e sem chaves de API. Importar valida tudo antes de gravar e só adiciona (nunca apaga nem sobrescreve).
- **Diagnóstico:** `CrashReporter` grava o log de crash (horário ISO com fuso, rota atual, últimos 40 W/E); `ExitReasonRecorder` registra ANR/crash nativo de execuções anteriores (Android 11+); `LogBuffer` é o buffer circular em memória. "Compartilhar" em Configurações gera `diagnostics/diagnostico.txt`.

## Design Tokens

- **Background:** `#080B14` (dark navy)
- **Primary accent:** `#00E5C8` (cyan)
- **Fonts:** Space Grotesk (titles), Inter (body), JetBrains Mono (prices/numbers)
- **Card shape:** `RoundedCornerShape(8.dp)`
- **Deal badge HOT:** orange/red gradient
- **Deal badge ATL:** cyan/teal gradient

## Documentation

Full documentation in `docs/`:
- `README.md` — Overview, stack, how to run
- `arquitetura/ARQUITETURA.md` — C4 diagrams, modules, data flow
- `backend/BANCO_DE_DADOS.md` — Room schema, ER diagram, DAO queries
- `backend/ENDPOINTS.md` — All external API endpoints consumed
- `api/CONTRATO_API.md` — Request/response contracts with examples
- `api/AUTENTICACAO.md` — API key management, encryption, interceptors
- `operacao/DEPLOY.md` — Build, signing, troubleshooting
- `operacao/TESTES.md` — Como rodar e escrever testes, o que está coberto
- `adr/` — Decisões de arquitetura (uma página cada)
- `revisao/2026-12-17-geral/` — Relatório, plano, execução e testes manuais da revisão geral de 2026-12
- `CHANGELOG.md` — Version history
