# Arquitetura — GameHunter

> Documento de visão arquitetural. Descreve os componentes, as interações e as decisões técnicas centrais do sistema.

**Última atualização:** 27/04/2026  
**Autor:** Deivison Costa

---

## Sumário

- [Visão Geral](#visão-geral)
- [Diagrama de Contexto (C4 — Nível 1)](#diagrama-de-contexto)
- [Diagrama de Contêineres (C4 — Nível 2)](#diagrama-de-contêineres)
- [Componentes Principais](#componentes-principais)
- [Fluxo de Dados](#fluxo-de-dados)
- [Integrações Externas](#integrações-externas)
- [Segurança](#segurança)
- [Escalabilidade e Limites Conhecidos](#escalabilidade-e-limites-conhecidos)

---

## Visão Geral

O GameHunter é um aplicativo Android nativo construído com **Clean Architecture multi-módulo** e padrão **MVVM + Unidirectional Data Flow**. O app consome múltiplas APIs externas (ITAD, RAWG, IGDB, Steam, OpenCritic, Epic, FreeToGame, GamerPower) para agregar informações de jogos, preços e deals. Os dados são persistidos localmente em banco SQLite via Room para suporte offline e histórico de preços. A UI é construída integralmente com Jetpack Compose e o gerenciamento de estado é feito via `StateFlow` + `collectAsState()`. A injeção de dependências é gerenciada pelo Hilt.

A direção de dependências segue o princípio da Clean Architecture: `feature → core/domain ← core/data`, com `feature → core/ui` para componentes compartilhados. `core/domain` não possui dependências Android — apenas Kotlin puro.

---

## Diagrama de Contexto

```mermaid
C4Context
    title Diagrama de Contexto — GameHunter

    Person(usuario, "Usuário", "Jogador PC que acompanha preços e deals de jogos")

    System(app, "GameHunter (Android)", "App de monitoramento de preços de jogos PC para múltiplas lojas digitais")

    System_Ext(itad, "IsThereAnyDeal API", "Fonte principal: preços, deals, histórico, bundles, assinaturas")
    System_Ext(rawg, "RAWG API", "Metadados de jogos: descrição, screenshots, gênero")
    System_Ext(igdb, "IGDB / Twitch API", "Trailers e vídeos de jogos")
    System_Ext(steam, "Steam Store / API", "DLCs, edições, pacotes, banner de evento, dados Steam")
    System_Ext(opencritic, "OpenCritic API", "Pontuações de crítica agregadas")
    System_Ext(epic, "Epic Games Store API", "Jogos gratuitos semanais da Epic")
    System_Ext(ftg, "FreeToGame API", "Catálogo de jogos free-to-play")
    System_Ext(gp, "GamerPower API", "Giveaways de jogos")
    System_Ext(ggdeals, "GG.deals API", "Preços de keyshops para jogos e DLCs (opcional)")

    Rel(usuario, app, "Usa", "Android")
    Rel(app, itad, "Consulta preços e deals", "HTTPS / REST")
    Rel(app, rawg, "Busca metadados", "HTTPS / REST")
    Rel(app, igdb, "Busca trailers", "HTTPS / REST")
    Rel(app, steam, "Busca DLCs, edições e banner", "HTTPS / REST")
    Rel(app, opencritic, "Busca scores de crítica", "HTTPS / REST")
    Rel(app, epic, "Busca jogos gratuitos", "HTTPS / REST")
    Rel(app, ftg, "Busca jogos F2P", "HTTPS / REST")
    Rel(app, gp, "Busca giveaways", "HTTPS / REST")
    Rel(app, ggdeals, "Busca preços keyshop", "HTTPS / REST")
```

---

## Diagrama de Contêineres

```mermaid
C4Container
    title Diagrama de Contêineres — GameHunter

    Person(usuario, "Usuário")

    Container_Boundary(app, "GameHunter (Android App)") {
        Container(ui, "Feature Modules (Compose UI)", "Kotlin / Jetpack Compose", "11 módulos de feature — cada um com Screen + ViewModel")
        Container(domain, "core:domain", "Kotlin puro", "Modelos de domínio, interfaces de repositório")
        Container(data, "core:data", "Kotlin / Room / DataStore", "Implementações de repositório, Room DB, DataStore, Hilt modules")
        Container(network, "core:network", "Kotlin / Retrofit / OkHttp", "Services, DTOs, interceptors, NetworkModule")
        ContainerDb(db, "Room Database (SQLite)", "dealhunter.db v6", "8 tabelas: games, deals, wishlist, saved_games, search_history, alert_log, price_history, price_alerts")
        Container(notif, "core:notifications", "WorkManager / AlarmManager", "PriceAlertWorker, scheduler, BootReceiver")
        Container(ds, "DataStore", "Jetpack DataStore / EncryptedSharedPreferences", "Preferências do usuário, API keys (AES-256), config de notificações")
    }

    System_Ext(apis, "APIs Externas", "ITAD, RAWG, IGDB, Steam, OpenCritic, Epic, FreeToGame, GamerPower, GG.deals")

    Rel(usuario, ui, "Interage", "Touch")
    Rel(ui, domain, "Usa modelos e interfaces", "")
    Rel(ui, data, "Via Hilt (injetado no ViewModel)", "")
    Rel(data, domain, "Implementa interfaces", "")
    Rel(data, network, "Chama APIs via", "Coroutines")
    Rel(data, db, "Lê/Escreve", "Room DAO")
    Rel(data, ds, "Lê/Escreve prefs", "DataStore / EncryptedSharedPrefs")
    Rel(network, apis, "Requisições HTTP", "HTTPS / REST")
    Rel(notif, data, "Usa repositórios via Hilt", "")
    Rel(notif, apis, "Verifica preços em background", "HTTPS")
```

---

## Componentes Principais

### `:app`
**Responsabilidade:** Ponto de entrada do app. Define o NavHost com todas as rotas, o BottomNavBar, e o tema global Material3.  
**Tecnologia:** Kotlin, Jetpack Compose Navigation, Hilt  
**Localização:** `app/src/main/java/com/dealhunter/app/`

---

### `:core:domain`
**Responsabilidade:** Camada de domínio pura. Contém modelos de dados (`Game`, `Deal`, `Price`, `WishlistItem`, etc.) e interfaces de repositório (`GameRepository`, `WishlistRepository`, `MyListRepository`, etc.). Sem dependências Android.  
**Tecnologia:** Kotlin puro  
**Localização:** `core/domain/src/main/java/com/dealhunter/app/core/domain/`

---

### `:core:data`
**Responsabilidade:** Implementações concretas dos repositórios. Orchestração entre API remota e cache local (Room). Gerencia DataStore para preferências e chaves de API.  
**Tecnologia:** Room 2.6.1, Paging 3, DataStore, Security Crypto, Hilt  
**Localização:** `core/data/src/main/java/com/dealhunter/app/core/data/`

Subcomponentes:
- `repository/` — `GameRepositoryImpl`, `WishlistRepositoryImpl`, `MyListRepositoryImpl`, `ApiKeyRepositoryImpl`, `PriceAlertRepositoryImpl`
- `database/` — `DealHunterDatabase`, entidades Room, DAOs
- `datastore/` — `ApiKeyDataStore` (AES-256), `UserPreferencesDataStore`, `NotificationConfigDataStore`, `PriceAlertPreferences`
- `paging/` — `DealsPagingSource`, `PopularDealsPagingSource`, `GameSearchPagingSource`

---

### `:core:network`
**Responsabilidade:** Toda a camada de rede. Define 10 interfaces Retrofit, DTOs (classes de desserialização), interceptors e o módulo Hilt de rede.  
**Tecnologia:** Retrofit 2.11.0, OkHttp 4.12.0, Kotlinx Serialization  
**Localização:** `core/network/src/main/java/com/dealhunter/app/core/network/`

Subcomponentes:
- `service/` — 10 interfaces Retrofit
- `dto/` — DTOs por API (`itad/`, `rawg/`, `steam/`, `ggdeals/`, etc.)
- `interceptor/` — `ApiKeyInterceptor`, `IgdbAuthInterceptor`, `RateLimitInterceptor`, `GgDealsApiKeyInterceptor`
- `di/NetworkModule.kt` — configura 10 OkHttpClients e 10 Retrofit services

---

### `:core:ui`
**Responsabilidade:** Design system compartilhado. Tema Material3, paleta de cores, tipografia, componentes Compose reutilizáveis (`DealBadge`, `PriceTag`, `GameCard`, etc.).  
**Tecnologia:** Jetpack Compose, Material3  
**Localização:** `core/ui/src/main/java/com/dealhunter/app/core/ui/`

---

### `:core:notifications`
**Responsabilidade:** Sistema de alertas de preço em background. Agenda verificações periódicas via AlarmManager, executa trabalho pesado no `PriceAlertWorker`, envia notificações push/email/WhatsApp.  
**Tecnologia:** WorkManager 2.10.0, AlarmManager, JavaMail (android-mail)  
**Localização:** `core/notifications/src/main/java/com/dealhunter/app/core/notifications/`

Componentes:
- `PriceAlertScheduler` — agenda alarmes exatos (`setExactAndAllowWhileIdle`)
- `PriceAlertAlarmReceiver` — `BroadcastReceiver` que dispara o Worker
- `PriceAlertWorker` — `@HiltWorker CoroutineWorker`: só o ciclo de vida do WorkManager (foreground opcional, retry até 5 tentativas)
- `PriceAlertRunner` — a verificação em si (lotes de 200 jogos), sem dependência de Android
- `AlertRunRecorder`, `AlertRunStatusStore`, `AlertRunHealth` — status da última verificação e recuperação de ciclo perdido
- `BootReceiver` — reagenda alarmes após reinicialização do dispositivo
- `NextRunCalculator` — calcula delay para próxima execução (diária/semanal com horário configurado)

---

### Feature Modules (12)
Cada feature module segue a estrutura: `presentation/[FeatureName]Screen.kt` + `[FeatureName]ViewModel.kt` + `components/`. ViewModels anotados com `@HiltViewModel`, expõem `StateFlow<UiState>`.

| Feature | Tela Principal | ViewModel |
|---|---|---|
| `:feature:home` | `HomeScreen` | `HomeViewModel` |
| `:feature:search` | `SearchScreen` | `SearchViewModel` |
| `:feature:deals` | `DealsScreen` | `DealsViewModel` |
| `:feature:game-detail` | `GameDetailScreen` | `GameDetailViewModel` |
| `:feature:my-list` | `MyListScreen` | `MyListViewModel` |
| `:feature:free-games` | `FreeGamesScreen` | `FreeGamesViewModel` |
| `:feature:settings` | `SettingsScreen` | `SettingsViewModel` |
| `:feature:wishlist` | `WishlistScreen` | — |
| `:feature:stores` | `StoresScreen` | — |
| `:feature:collection` | `CollectionScreen` | — |
| `:feature:media-viewer` | `MediaViewerScreen` | — |
| `:feature:events` | `EventsScreen` | `EventsViewModel` |

---

## Fluxo de Dados

### Fluxo Principal — Tela de Detalhe do Jogo

```mermaid
sequenceDiagram
    actor U as Usuário
    participant S as GameDetailScreen
    participant VM as GameDetailViewModel
    participant R as GameRepositoryImpl
    participant DB as Room (GameDao)
    participant API as ITAD API

    U->>S: Navega para jogo (gameId)
    S->>VM: collectAsState(uiState)
    VM->>R: getGame(gameId)
    R->>DB: getById(gameId)
    DB-->>R: GameEntity? (cache)
    alt Cache válido (< 30 min)
        R-->>VM: Game (do cache)
    else Cache expirado ou ausente
        R->>API: GET games/info/v2?id=gameId
        API-->>R: ItadGameInfoDto
        R->>DB: upsert(GameEntity)
        R-->>VM: Game (da API)
    end
    VM->>R: getGamePrices(gameId) [async]
    R->>API: POST games/prices/v3
    API-->>R: List<ItadPriceDto>
    R-->>VM: List<Price>
    VM->>S: uiState.update { copy(game, prices, ...) }
    S-->>U: Renderiza preços e informações
```

### Fluxo de Alerta de Preço (Background)

```mermaid
sequenceDiagram
    participant AM as AlarmManager
    participant BR as PriceAlertAlarmReceiver
    participant WM as WorkManager
    participant W as PriceAlertWorker
    participant R as GameRepositoryImpl
    participant N as PriceAlertNotifier

    AM->>BR: Dispara alarme (setExactAndAllowWhileIdle)
    BR->>WM: enqueueUniqueWork(PriceAlertWorker)
    BR->>AM: Reagenda próximo alarme
    WM->>W: doWork()
    W->>R: getSavedGames() → batch de até 200 jogos
    R->>R: POST games/prices/v3 (batch)
    R-->>W: preços atuais
    W->>W: Verifica AlertType (PERCENTAGE / MAX_PRICE)
    alt Preço atingiu alerta
        W->>N: sendNotification(push/email/WhatsApp)
        W->>R: Salva AlertLog
    end
    W-->>WM: Result.success()
```

---

## Integrações Externas

| Sistema | Base URL | Protocolo | Finalidade |
|---|---|---|---|
| IsThereAnyDeal | `https://api.isthereanydeal.com/` | REST / JSON | Preços, deals, histórico, bundles, assinaturas, lojas |
| RAWG | `https://api.rawg.io/api/` | REST / JSON | Metadados de jogos, screenshots, trailers |
| IGDB (Twitch) | `https://api.igdb.com/v4/` | REST / JSON (POST) | Trailers e vídeos de jogos |
| Steam API | `https://api.steampowered.com/` | REST / JSON | Dados de jogador, achievements |
| Steam Store | `https://store.steampowered.com/` | REST / JSON | DLCs, edições, appdetails, packagedetails |
| OpenCritic | `https://api.opencritic.com/api/` | REST / JSON | Scores de crítica agregados |
| Epic Games | `https://store-site-backend-static.ak.epicgames.com/` | REST / JSON | Jogos gratuitos semanais |
| FreeToGame | `https://www.freetogame.com/api/` | REST / JSON | Catálogo F2P |
| GamerPower | `https://www.gamerpower.com/api/` | REST / JSON | Giveaways de jogos |

---

## Segurança

**Autenticação de usuário:** Não há — o app não possui contas de usuário.

**Autenticação com APIs externas:** API Keys gerenciadas pelo usuário, armazenadas com AES-256-GCM via `EncryptedSharedPreferences` (Security Crypto 1.1.0-alpha06). O ITAD exige chave obrigatória; RAWG, IGDB e Steam são opcionais.

**Comunicação:** Todas as requisições usam HTTPS. OkHttp valida certificados TLS por padrão.

**Dados sensíveis:** API keys nunca ficam em texto plano. `ApiKeyDataStore` usa `MasterKey` com esquema `AES256_GCM`. Em caso de corrupção do arquivo criptografado, o app deleta e recria; fallback para `SharedPreferences` comum se necessário.

**Dados do usuário:** Todos os dados (lista, wishlist, histórico) ficam localmente no dispositivo em `dealhunter.db`. Nenhum dado é enviado para servidores próprios.

**Vulnerabilidades conhecidas:** `security-crypto 1.1.0-alpha06` ainda em alpha — acompanhar releases estáveis.

---

## Escalabilidade e Limites Conhecidos

| Limitação | Impacto | Mitigação atual |
|---|---|---|
| Rate limit das APIs externas | 429 Too Many Requests em uso intenso | `RateLimitInterceptor` com retry exponencial (1s, 2s, 4s; max 3 tentativas) |
| Cap de 20 DLCs por jogo | DLCs além de 20 não são exibidas | Link "Ver mais no Steam" exibido quando `totalDlcCount > 20` |
| Steam Store não suporta batch em `appdetails` | N chamadas para N DLCs/pacotes | `Semaphore(5)` + `delay(100ms)` entre chamadas para evitar throttle |
| Paginação offset-based (ITAD deals) | Inconsistência se novos deals entrarem durante a paginação | `DealsPagingSource` detecta páginas consecutivas vazias e para (max 3) |
| Sem cache de imagens persistido | Recarga de imagens ao abrir novamente | Coil tem cache em memória + disco por padrão |
| `GameSearchPagingSource` não é paginada | Retorna apenas primeira página da busca ITAD | API ITAD de search não suporta offset — limitação da API |
| Room `exportSchema = false` | Sem arquivos de migration versionados | Incrementar versão do banco exige migration manual ou `fallbackToDestructiveMigration` |
