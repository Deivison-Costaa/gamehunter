# Telas e Fluxos de Navegação — GameHunter

> Mapa completo de telas, rotas, deep links e os fluxos de uso mais comuns. Use este documento para reproduzir bugs reportados ou desenhar novos fluxos.

**Versão coberta:** `v1.8.0`
**Última atualização:** 27/04/2026

---

## Sumário

- [Mapa de Telas](#mapa-de-telas)
- [Rotas de Navegação (NavGraph)](#rotas-de-navegação-navgraph)
- [Deep Links](#deep-links)
- [Fluxos de Usuário](#fluxos-de-usuário)
- [Estados Globais](#estados-globais)
- [Comportamento de Back Stack](#comportamento-de-back-stack)

---

## Mapa de Telas

### Bottom Navigation (5 abas)

```
┌──────────┬──────────┬──────────┬──────────┬──────────┐
│  Home    │ Buscar   │  Deals   │  Lista   │ Gratuitos│
│   🏠     │    🔎    │   🏷️     │    📋    │    🆓    │
└──────────┴──────────┴──────────┴──────────┴──────────┘
```

| Aba | Rota | Composable | ViewModel |
|---|---|---|---|
| Home | `home` | `HomeScreen` | `HomeViewModel` |
| Buscar | `search` | `SearchScreen` | `SearchViewModel` |
| Deals | `deals` | `DealsScreen` | `DealsViewModel` |
| Lista | `my-list` | `MyListScreen` | `MyListViewModel` |
| Gratuitos | `free-games` | `FreeGamesScreen` | `FreeGamesViewModel` |

### Telas de Detalhe (acessadas via navegação)

| Tela | Rota | Composable |
|---|---|---|
| Detalhe do jogo | `game/{gameId}` | `GameDetailScreen` |
| Visualizador de mídia | `game/{gameId}/media/{mediaIndex}` | `MediaViewerScreen` |

### Telas de Menu (não estão na bottom nav, acessíveis via TopBar/Settings)

| Tela | Rota | Composable | Estado |
|---|---|---|---|
| Configurações | `settings` | `SettingsScreen` | ✅ Funcional |
| Calendário de Promoções | `events` | `EventsScreen` | ✅ Funcional (v1.10.0 — C.12 PR1) |
| Wishlist | `wishlist` | `WishlistScreen` | ⚠️ Placeholder |
| Coleção | `collection` | `CollectionScreen` | ⚠️ Placeholder |
| Lojas | `stores` | `StoresScreen` | ⚠️ Placeholder |

---

## Rotas de Navegação (NavGraph)

```mermaid
graph TD
    A[MainActivity] --> B(BottomNavBar)

    B --> H[Home]
    B --> S[Search]
    B --> D[Deals]
    B --> M[My List]
    B --> F[Free Games]

    H --> GD[Game Detail]
    S --> GD
    D --> GD
    M --> GD
    F --> GD
    F -.External URL.-> EXT[Browser/Loja]

    GD --> MV[Media Viewer]
    GD -.External URL.-> EXT

    H --> SET[Settings]
    M --> SET
    SET --> H

    H --> WL[Wishlist]
    H --> COL[Collection]
    H --> ST[Stores]
    H --> EV[Events Calendar]
    ST --> D

    style WL fill:#ffeecc
    style COL fill:#ffeecc
    style ST fill:#ffeecc
```

> Telas em amarelo (Wishlist, Collection, Stores) são placeholders nesta versão.

**Comportamento da BottomNavBar:**

- Usa `saveState = true` e `restoreState = true` — cada aba mantém seu próprio back stack.
- `popUpTo(graph.findStartDestination().id)` evita empilhamento ao trocar de aba.
- `launchSingleTop = true` evita múltiplas instâncias da mesma rota.

---

## Deep Links

Todos os deep links usam o esquema `dealHunter://`. Declarados em `app/src/main/AndroidManifest.xml` no `intent-filter` da `MainActivity`.

| Deep Link | Tela alvo | Caso de uso |
|---|---|---|
| `dealHunter://home` | Home | Notificação informativa |
| `dealHunter://game/{gameId}` | Detalhe do jogo | Push de queda de preço |
| `dealHunter://deals?store={storeId}&minDiscount={value}` | Deals (filtrado) | Atalho de loja específica |
| `dealHunter://my-list` | My List | Atalho de homescreen |
| `dealHunter://free-games` | Free Games | Push semanal Epic Games |
| `dealHunter://settings/api-keys` | Settings (foco em API keys) | Banner "configure ITAD" |
| `dealHunter://settings/notifications` | Settings (foco em notificações) | Pedido de permissão |
| `dealHunter://price-alert/{gameId}` | My List + dialog do alerta | Atalho de notificação |
| `dealHunter://events` | Calendário de Promoções | Push "Summer Sale começa amanhã" (futuro) |

**Testar deep link via ADB:**

```bash
adb shell am start -W -a android.intent.action.VIEW \
  -d "dealHunter://game/018d937f-590b-7177-0000-000000000000" \
  com.dealhunter.app.debug
```

---

## Fluxos de Usuário

### F1 — Primeira execução (cold start)

```mermaid
sequenceDiagram
    actor U as Usuário
    participant L as Launcher
    participant H as HomeScreen
    participant S as SettingsScreen
    participant DS as ApiKeyDataStore

    U->>L: Toca no ícone do app
    L->>H: Abre Home
    H->>DS: getItadKey()
    DS-->>H: null
    H-->>U: Banner "Configure sua API key"
    U->>H: Toca no banner
    H->>S: Navega para Settings
    U->>S: Cola sua chave ITAD
    S->>S: Valida chave (test request)
    S->>DS: Salva (criptografada AES-256-GCM)
    S->>S: ProcessPhoenix.triggerRebirth()
    Note over U,S: App reinicia
    U->>H: Vê deals carregando normalmente
```

### F2 — Encontrar uma promoção e comprar

```mermaid
sequenceDiagram
    actor U as Usuário
    participant H as HomeScreen
    participant D as DealsScreen
    participant GD as GameDetailScreen
    participant Store as Loja externa

    U->>H: Vê seção "Populares em promoção"
    U->>H: Toca em "Ver tudo"
    H->>D: Navega para Deals
    U->>D: Aplica filtro: "Steam" + "≥50% off"
    D-->>U: Lista filtrada
    U->>D: Toca no card de Elden Ring
    D->>GD: Navega para detalhe
    GD-->>U: Mostra preço por loja, ATL, gráfico, DLCs
    U->>GD: Toca no card "Steam — R$ 119,99"
    GD->>Store: Intent.ACTION_VIEW (URL Steam)
    Store-->>U: Abre página da loja no navegador
```

### F3 — Configurar alerta de preço para um jogo

```mermaid
sequenceDiagram
    actor U as Usuário
    participant GD as GameDetailScreen
    participant ML as MyListScreen
    participant DB as Room (price_alerts)
    participant SCH as PriceAlertScheduler
    participant AM as AlarmManager

    U->>GD: Toca no botão "Salvar"
    GD->>DB: insert into saved_games
    GD-->>U: Bookmark fica preenchido
    U->>ML: Navega para Minha Lista
    U->>ML: Long-click no jogo
    ML-->>U: Dialog "Alerta de preço"
    U->>ML: Define "Alertar quando ≤ R$ 80"
    ML->>DB: insert into price_alerts
    ML->>SCH: scheduleNext()
    SCH->>AM: setExactAndAllowWhileIdle(diário 09h)
    AM-->>SCH: agendado
    Note over AM: 24h depois...
    AM->>SCH: dispara PriceAlertAlarmReceiver
```

### F4 — Receber alerta e abrir o jogo

```mermaid
sequenceDiagram
    participant W as PriceAlertWorker
    participant API as ITAD API
    participant N as PriceAlertNotifier
    participant SYS as Sistema Android
    actor U as Usuário
    participant GD as GameDetailScreen

    W->>API: POST games/prices/v3 (batch 200 jogos)
    API-->>W: preços atuais
    W->>W: Verifica alertas (PERCENTAGE / MAX_PRICE)
    W->>N: send(gameId, price, channel=PUSH)
    N->>SYS: postNotification(...)
    SYS-->>U: 🔔 "Elden Ring: R$ 79,99 (Steam)"
    U->>SYS: Toca na notificação
    SYS->>GD: Deep link dealHunter://price-alert/{gameId}
    GD-->>U: Abre detalhe + dialog do alerta
```

### F5 — Resgatar jogo grátis na Epic

```mermaid
sequenceDiagram
    actor U as Usuário
    participant FG as FreeGamesScreen
    participant Epic as Epic Store

    U->>FG: Abre aba "Gratuitos"
    FG->>FG: Carrega 3 seções (Epic / F2P / Giveaways)
    FG-->>U: Vê "Control Ultimate Edition — Grátis"
    U->>FG: Toca no card
    FG->>Epic: Intent.ACTION_VIEW (Epic Store URL)
    Epic-->>U: Abre Epic Store / app na página do jogo
```

### F6 — Modo offline

```mermaid
sequenceDiagram
    actor U as Usuário
    participant ML as MyListScreen
    participant DB as Room (saved_games)

    Note over U: Sem internet
    U->>ML: Abre Minha Lista
    ML->>DB: getAll()
    DB-->>ML: List<SavedGameEntity> com snapshot
    ML-->>U: Mostra preços do último carregamento
    Note over U,ML: Sem badge de "offline" explícita (gap conhecido)
```

---

## Estados Globais

Estados que afetam várias telas simultaneamente, persistidos em DataStore:

| Estado | Chave DataStore | Default | Onde lê |
|---|---|---|---|
| Modo de visualização (grid/list) | `view_mode` | `GRID` | Deals, MyList |
| Toggle global keyshop | `keyshop_enabled` | `true` | Home, Deals, MyList, GameDetail |
| Lojas keyshop ignoradas | `ignored_keyshop_stores` | `[]` | GameDetail (KeyshopPriceSection) |
| Jogos com keyshop opt-out | `ignored_keyshop_game_ids` | `[]` | GameDetail, listagens |
| Campo de ordenação MyList | `my_list_sort_field` | `SAVED_AT` | MyList |
| Direção de ordenação MyList | `my_list_sort_direction` | `DESCENDING` | MyList |
| Modo de notificação | `notification_mode` | `DAILY` | Settings, Worker |
| Horário de notificação | `notification_hour`, `notification_minute` | `09:00` | Scheduler |

---

## Comportamento de Back Stack

| Cenário | Comportamento esperado |
|---|---|
| Em Home → toca em jogo → detalhe → back | Volta para Home preservando scroll |
| Troca de aba: Home → Deals | Cada aba mantém estado próprio (`saveState`) |
| Em Deals → detalhe → settings → back | Volta para detalhe (settings empilha sobre a aba atual) |
| Em qualquer tela → push notification → detalhe | Deep link leva direto para detalhe; back retorna para Home |
| Em detalhe → media viewer → back | Volta para detalhe na posição certa do pager |
| Foreground após swipe-out (process death) | DataStore restaura preferências; Room mantém estado |

---

## Veja também

- [arquitetura/DIAGRAMAS.md](./arquitetura/DIAGRAMAS.md) — Diagramas C4 e de sequência
- [FEATURES.md](./FEATURES.md) — Catálogo completo de features
- [api/AUTENTICACAO.md](./api/AUTENTICACAO.md) — Detalhes do fluxo de configuração de chaves
