# Diagramas — GameHunter

> Coleção de diagramas Mermaid: contexto, contêineres, componentes, sequência, estados e dependências entre módulos. Renderizam nativamente no GitHub.

**Última atualização:** 27/04/2026

---

## Sumário

- [C4 — Nível 1: Contexto](#c4--nível-1-contexto)
- [C4 — Nível 2: Contêineres](#c4--nível-2-contêineres)
- [C4 — Nível 3: Componentes do GameRepository](#c4--nível-3-componentes-do-gamerepository)
- [Dependências entre Módulos Gradle](#dependências-entre-módulos-gradle)
- [Pipeline de Notificações](#pipeline-de-notificações)
- [Máquina de Estados — UI](#máquina-de-estados--ui)
- [Sequência — Carregamento de Game Detail](#sequência--carregamento-de-game-detail)
- [Sequência — Configuração de API Key com Validação](#sequência--configuração-de-api-key-com-validação)

---

## C4 — Nível 1: Contexto

> Veja em `arquitetura/ARQUITETURA.md` o diagrama `C4Context` original (mantido lá para evitar duplicação). Sumário: o app é o sistema central; o usuário é o ator; 9 APIs externas (ITAD, RAWG, IGDB, Steam Web, Steam Store, GG.deals, Epic, FreeToGame, GamerPower, OpenCritic) fornecem todos os dados.

---

## C4 — Nível 2: Contêineres

> Versão simplificada para visão arquitetural rápida. Para a versão completa veja `ARQUITETURA.md`.

```mermaid
flowchart TB
    User([👤 Usuário])

    subgraph Device["📱 Dispositivo Android"]
        UI["UI Layer<br/>(11 feature modules — Compose)"]
        DOM["Domain Layer<br/>(modelos + interfaces)"]
        DATA["Data Layer<br/>(repositórios + cache)"]
        NET["Network Layer<br/>(Retrofit + interceptors)"]
        NOTIF["Notifications Layer<br/>(WorkManager + AlarmManager)"]
        DB[("Room SQLite<br/>dealhunter.db v6")]
        DS[("DataStore<br/>+ EncryptedSharedPrefs")]
    end

    subgraph External["☁️ APIs Externas"]
        ITAD[ITAD]
        RAWG[RAWG]
        IGDB[IGDB]
        STEAM[Steam Web/Store]
        GGD[GG.deals]
        EPIC[Epic]
        FTG[FreeToGame]
        GP[GamerPower]
        OC[OpenCritic]
    end

    User -->|toca| UI
    UI -->|injeta via Hilt| DOM
    UI -->|coleta StateFlow| DATA
    DATA --> DOM
    DATA -->|chama| NET
    DATA -->|lê/escreve| DB
    DATA -->|lê/escreve| DS
    NOTIF --> DATA
    NET -->|HTTPS| ITAD
    NET --> RAWG
    NET --> IGDB
    NET --> STEAM
    NET --> GGD
    NET --> EPIC
    NET --> FTG
    NET --> GP
    NET --> OC
```

---

## C4 — Nível 3: Componentes do GameRepository

> O `GameRepositoryImpl` (1109 linhas) é o orquestrador central. Ele combina dados de múltiplas fontes para responder uma única chamada do ViewModel.

```mermaid
flowchart LR
    VM[GameDetailViewModel]

    subgraph GR["GameRepositoryImpl"]
        ENRICH[enrichDealsWithKeyshopPrice]
        FETCH_BANNERS[fetchFrontpageBanners]
        GET_GAME[getGame]
        GET_PRICES[getGamePrices]
        GET_DLCS[getGameDlcs]
    end

    subgraph DAOs["Room DAOs"]
        GameDao
        DealDao
        SavedGameDao
        PriceHistoryDao
    end

    subgraph Services["Retrofit Services"]
        Itad[ItadApiService]
        Rawg[RawgApiService]
        SteamStore[SteamStoreApiService]
        GgDeals[GgDealsApiService]
        OC[OpenCriticApiService]
    end

    VM --> GET_GAME
    VM --> GET_PRICES
    VM --> GET_DLCS

    GET_GAME --> GameDao
    GET_GAME --> Itad
    GET_GAME --> Rawg
    GET_GAME --> OC

    GET_PRICES --> Itad
    GET_PRICES --> ENRICH
    ENRICH --> GgDeals

    GET_DLCS --> SteamStore
    GET_DLCS --> Itad
    GET_DLCS --> ENRICH

    FETCH_BANNERS --> SteamStore
```

---

## Dependências entre Módulos Gradle

> Direção das setas = "depende de". A regra de ouro é: **`feature/*` depende de `core/*`, mas nunca o contrário**.

```mermaid
flowchart TB
    APP[":app"]

    subgraph FEATURES["Features"]
        F_HOME[":feature:home"]
        F_SEARCH[":feature:search"]
        F_DEALS[":feature:deals"]
        F_DETAIL[":feature:game-detail"]
        F_MYLIST[":feature:my-list"]
        F_FREE[":feature:free-games"]
        F_SETTINGS[":feature:settings"]
        F_WL[":feature:wishlist"]
        F_COL[":feature:collection"]
        F_STORES[":feature:stores"]
        F_MV[":feature:media-viewer"]
    end

    subgraph CORE["Core"]
        C_DOMAIN[":core:domain"]
        C_DATA[":core:data"]
        C_NETWORK[":core:network"]
        C_UI[":core:ui"]
        C_NOTIF[":core:notifications"]
    end

    APP --> F_HOME & F_SEARCH & F_DEALS & F_DETAIL & F_MYLIST & F_FREE & F_SETTINGS & F_WL & F_COL & F_STORES & F_MV
    APP --> C_NOTIF
    APP --> C_UI

    F_HOME & F_SEARCH & F_DEALS & F_DETAIL & F_MYLIST & F_FREE & F_SETTINGS & F_WL & F_COL & F_STORES & F_MV --> C_DOMAIN
    F_HOME & F_SEARCH & F_DEALS & F_DETAIL & F_MYLIST & F_FREE & F_SETTINGS --> C_DATA
    F_HOME & F_SEARCH & F_DEALS & F_DETAIL & F_MYLIST & F_FREE & F_SETTINGS & F_WL & F_COL & F_STORES & F_MV --> C_UI

    C_DATA --> C_DOMAIN & C_NETWORK
    C_NETWORK --> C_DOMAIN
    C_NOTIF --> C_DATA & C_DOMAIN
```

---

## Pipeline de Notificações

> Como um alerta de preço sai do AlarmManager até virar uma notificação push ou e-mail.

```mermaid
flowchart LR
    BOOT[Boot do dispositivo] --> BR[BootReceiver]
    BR --> SCH[PriceAlertScheduler]
    USER[Usuário salva alerta] --> SCH

    SCH -->|setExactAndAllowWhileIdle| AM[AlarmManager]
    AM -->|Disparo agendado| AR[PriceAlertAlarmReceiver]
    AR -->|enqueueUniqueWork| WM[WorkManager]
    AR -->|reagenda| AM

    WM --> W[PriceAlertWorker<br/>@HiltWorker]
    W -->|batch 200 jogos| API[ITAD API]
    API --> W
    W -->|verifica thresholds| LOG[(alert_log)]
    LOG -->|dedup 22h| W

    W --> N[PriceAlertNotifier]
    N --> PUSH[🔔 Push Notification]
    N --> EMAIL[📧 E-mail SMTP]
    N --> WPP[💬 WhatsApp Intent]
```

---

## Máquina de Estados — UI

> Toda tela "carregadora" segue esta máquina via `sealed class UiState<T>`.

```mermaid
stateDiagram-v2
    [*] --> Loading: tela montada
    Loading --> Success: API/cache retornou dados
    Loading --> Error: exceção / 4xx / 5xx
    Loading --> Locked: API key não configurada (apenas Home/Deals)

    Success --> Loading: pull-to-refresh
    Error --> Loading: usuário toca em "Tentar novamente"
    Locked --> Loading: usuário sai e volta após salvar key

    Success --> [*]
    Error --> [*]
    Locked --> [*]
```

---

## Sequência — Carregamento de Game Detail

```mermaid
sequenceDiagram
    actor U as Usuário
    participant S as GameDetailScreen
    participant VM as GameDetailViewModel
    participant R as GameRepositoryImpl
    participant DB as Room
    participant ITAD as ITAD API
    participant SS as Steam Store
    participant GGD as GG.deals
    participant OC as OpenCritic

    U->>S: Abre detalhe de Elden Ring
    S->>VM: collectAsState(uiState)

    par Carregamento paralelo
        VM->>R: getGame(gameId)
        R->>DB: gameDao.getById()
        alt cache válido
            DB-->>R: GameEntity
        else cache expirado
            R->>ITAD: GET games/info/v2
            ITAD-->>R: ItadGameInfoDto
            R->>DB: upsert
        end
        R-->>VM: Game
    and
        VM->>R: getGamePrices(gameId)
        R->>ITAD: POST games/prices/v3
        ITAD-->>R: List<ItadPriceDto>
        R->>GGD: GET v1/prices/by-steam-app-id
        GGD-->>R: keyshop prices
        R->>R: enrichDealsWithKeyshopPrice
        R-->>VM: List<Price>
    and
        VM->>R: getGameDlcs(gameId)
        R->>SS: GET api/appdetails (com Semaphore)
        SS-->>R: List<DLC>
        R->>ITAD: POST lookup/id/shop/61/v1
        ITAD-->>R: ITAD UUIDs dos DLCs
        R-->>VM: List<GameDlc>
    and
        VM->>R: getCriticScore(title)
        R->>OC: GET game/search + game/{id}
        OC-->>R: score + tier
        R-->>VM: CriticScore
    end

    VM->>S: uiState.update { Success(...) }
    S-->>U: Renderiza tudo
```

---

## Sequência — Configuração de API Key com Validação

```mermaid
sequenceDiagram
    actor U as Usuário
    participant S as SettingsScreen
    participant VM as SettingsViewModel
    participant R as ApiKeyRepository
    participant DS as ApiKeyDataStore
    participant ITAD as ITAD API
    participant PP as ProcessPhoenix

    U->>S: Cola chave no campo ITAD
    U->>S: Toca em "Testar"
    S->>VM: onTestItadKey(key)
    VM->>R: validateItadKey(key)
    R->>ITAD: GET games/search/v1?title=test (com a key candidata)

    alt HTTP 200
        ITAD-->>R: Lista (qualquer)
        R-->>VM: ValidationResult.Valid
        VM-->>S: ✅ "Chave válida"
        U->>S: Toca em "Salvar"
        S->>VM: onSaveItadKey(key)
        VM->>DS: saveItadKey(key)
        DS->>DS: AES256-GCM encrypt → arquivo
        DS-->>VM: success
        VM-->>S: Toast + dialog "Reiniciar para aplicar?"
        U->>S: Toca em "Reiniciar"
        S->>PP: triggerRebirth()
        Note over PP: Processo morre e renasce
    else HTTP 401/403
        ITAD-->>R: erro
        R-->>VM: ValidationResult.Invalid
        VM-->>S: ❌ "Chave inválida"
    else IOException
        R-->>VM: ValidationResult.NetworkError
        VM-->>S: ⚠️ "Falha de conexão — tente novamente"
    end
```

---

## Veja também

- [ARQUITETURA.md](./ARQUITETURA.md) — Visão arquitetural completa
- [../api/AUTENTICACAO.md](../api/AUTENTICACAO.md) — Detalhes do fluxo de autenticação
- [../TELAS_E_FLUXOS.md](../TELAS_E_FLUXOS.md) — Mapas de navegação adicionais
