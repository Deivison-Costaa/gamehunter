# Catálogo de Features — GameHunter

> Visão de produto: tudo que o usuário consegue fazer no app, organizado por contexto. Use este documento como referência rápida ao escrever release notes ou descrição da Play Store.

**Versão coberta:** `v1.25.4`
**Última atualização:** 23/05/2026

---

## Sumário

- [Personas](#personas)
- [Mapa de Features por Tela](#mapa-de-features-por-tela)
- [Features Transversais](#features-transversais)
- [Features Removidas, Pausadas ou Pendentes](#features-removidas-pausadas-ou-pendentes)
- [Matriz de Capacidades por API](#matriz-de-capacidades-por-api)

---

## Personas

| Persona | Necessidade primária | Telas mais usadas |
|---|---|---|
| **Caçador de promoções** | Ver melhores descontos do dia, comparar lojas | Home, Deals, Game Detail |
| **Wishlister** | Acompanhar jogos específicos e ser avisado de queda de preço | My List, Settings (notificações) |
| **Free-game collector** | Não perder nenhum jogo grátis (Epic, GOG, GamerPower) | Free Games |
| **Pesquisador de catálogo** | Descobrir histórico de preço e all-time low antes de comprar | Search, Game Detail |

---

## Mapa de Features por Tela

### 🏠 Home (`HomeScreen.kt`)

| Feature | Status | Origem dos dados |
|---|---|---|
| Banner de evento principal da Steam (scraping da frontpage) | ✅ Implementado em v1.8.0 | Steam Store HTML + regex |
| Seção "Populares em promoção" (carrossel) | ✅ | ITAD `stats/most-popular/v1` + `games/prices/v3` |
| Seção "Mais recentes" (carrossel) | ✅ | ITAD `deals/v2?sort=newest` |
| Banner "Configure sua API Key" se ITAD não estiver configurada | ✅ | Estado local (`ApiKeyDataStore`) |
| Pull-to-refresh | ✅ | Re-execução paralela das três seções |
| Atalho de engrenagem para Settings | ✅ | Navegação local |
| Atalho de calendário para Eventos de Promoção | ✅ Implementado em v1.10.0 | Navegação local (`dealHunter://events`) |

### 📅 Calendário de Eventos (`EventsScreen.kt`)

| Feature | Status | Origem dos dados |
|---|---|---|
| Lista cronológica de eventos sazonais da Steam | ✅ Implementado em v1.10.0 (C.12 PR1) | JSON estático em `feature/events/src/main/assets/sale_calendar.json` |
| 3 seções: Em andamento / Próximos / Recentes (últimos 30d) | ✅ | Cálculo local baseado em `Instant.now()` |
| Cards com emoji do tipo, nome, range de datas e badge de status | ✅ | UI local |
| Sales principais (Major Sales) destacadas com borda primária | ✅ | Flag `isMajor` no JSON |
| 30 eventos cobrindo 2026 (Spring/Summer/Autumn/Winter Sale, Steam Next Fest, themed fests, Lunar New Year) | ✅ | Guide-fonte Steamworks #3551619192 |
| Cache Room + fetch remoto com TTL 24h e fallback offline | ✅ Implementado em v1.11.0 (C.12 PR2) | `raw.githubusercontent.com/Deivison-Costaa/gamehunter/master/docs/data/sale_calendar.json` |
| Countdown badges "Começa em Xd" / "Termina em Xd" + pull-to-refresh | ⏳ Pendente em PR3 | UI |

### 🔎 Busca (`SearchScreen.kt`)

| Feature | Status | Origem dos dados |
|---|---|---|
| Busca por título com debounce | ✅ | ITAD `games/search/v1` |
| Histórico de buscas persistido | ✅ | Tabela `search_history` |
| Limpar campo (botão X) | ✅ | UI |
| Estados: vazio, loading, erro, resultados | ✅ | `UiState<List<Game>>` |
| Toque no resultado abre detalhe | ✅ | Navegação `game/{gameId}` |

### 🏷️ Deals (`DealsScreen.kt`)

| Feature | Status | Origem dos dados |
|---|---|---|
| Feed paginado (Paging 3) | ✅ | `DealsPagingSource` |
| Filtro por loja (FilterBottomSheet) | ✅ | ITAD `service/shops/v1` |
| **Filtro de loja — Opção 1 (melhor preço)**: ao filtrar por uma loja, só aparecem jogos onde ela tem o menor preço | ✅ v1.20.0 | `DealsPagingSource.filterToStoreLeader` + ITAD `games/prices/v3` |
| **Chip Keyshop oculto quando GG.deals desativado** | ✅ v1.20.0 | `FilterBottomSheet.keyshopEnabled` |
| Filtro por desconto mínimo (slider) | ✅ | Filtro local + query param |
| Filtro por faixa de preço (min/max) | ✅ | Filtro local |
| Ordenação (trending/price/discount/newest) | ✅ | ITAD `deals/v2?sort=` |
| Toggle Grid ↔ Lista (FAB) com estado persistido | ✅ | DataStore `view_mode` |
| Pull-to-refresh | ✅ | Invalida o `PagingSource` |
| Deep link `dealHunter://deals?store=...&minDiscount=...` | ✅ | NavGraph |

### 🎮 Detalhe do Jogo (`GameDetailScreen.kt` — 1479 linhas)

| Feature | Status | Origem dos dados |
|---|---|---|
| Carrossel de screenshots e trailers | ✅ | RAWG + IGDB + ExoPlayer (Media3) |
| Visualizador fullscreen (`MediaViewerScreen`) | ✅ | Navegação `game/{id}/media/{idx}` |
| Preços por loja com badges ATL / HOT / FREE | ✅ | ITAD `games/prices/v3` |
| Preço all-time low + comparação visual | ✅ | ITAD `games/historylow/v1` |
| Histórico de preços (gráfico Vico) | ✅ | ITAD `games/history/v2` |
| Bundles ativos (Humble, Fanatical) | ✅ | ITAD `games/bundles/v2` |
| Serviços de assinatura (Game Pass, EA Play, Prime) | ✅ | ITAD `games/subs/v1` |
| DLCs com preço e desconto | ✅ | Steam Store `appdetails` + ITAD `lookup/id/shop/61/v1` |
| Edições/pacotes Steam | ✅ | Steam Store `packagedetails` + ITAD lookup |
| Score OpenCritic + tier visual | ✅ | OpenCritic `game/search` + `game/{id}` |
| **Short description** — tagline curto do topo da página Steam | ✅ v1.23.0 | Steam `api/appdetails` (`short_description`, `l=brazilian`) |
| **Avaliações Steam** — Global e Português (BR), label + % + barra de progresso + total | ✅ v1.23.0 | Steam `appreviews/{appId}` (`purchase_type=steam`, `filter_offtopic_activity=1`) |
| **"Sobre o jogo"** — seção expansível com HTML parseado (texto + imagens + vídeos inline com ExoPlayer, auto-play muted loop); parser prefere WebM/VP9 sobre MP4; poster cobre o SurfaceView até o primeiro frame, permanece como fallback se o vídeo falhar; `setEnableDecoderFallback(true)` garante fallback para software decoder; "Mostrar menos" rola de volta ao início da seção | ✅ v1.23.0 / fix v1.23.1 | Steam `api/appdetails` (`detailed_description`) |
| **Requisitos do Sistema** — seção colapsável com blocos "Mínimos" e "Recomendados" | ✅ v1.23.0 | Steam `api/appdetails` (`pc_requirements`) |
| **Zoom em imagens do "Sobre o jogo"** — overlay fullscreen com pinch-to-zoom 5×, rotação livre, barras do sistema e BottomNavBar ocultadas | ✅ v1.23.0 | `DescriptionImageOverlay` + `ZoomableDescriptionImage`; callbacks `onHideBottomBar/onShowBottomBar` via MainActivity → NavGraph → GameDetailScreen |
| **Zoom na imagem de capa** — toque no banner abre o mesmo overlay | ✅ v1.23.0 | Reutiliza `DescriptionImageOverlay` |
| **Steam categories** — chips `AssistChip` com ícones Material (18 categorias mapeadas) em seção colapsável "Recursos (N)"; filtro automático de acessibilidade por ID e palavras-chave | ✅ v1.24.0 | Steam `api/appdetails` (`categories[]`); `CategoryChip.kt`; `isAccessibilityCategory()` por ID + keywords |
| **Conquistas Steam** — botão "Conquistas (N)" abre BottomSheet com lista completa, descrições (incluindo ocultas), ícones e % de desbloqueio global, ordenadas por % decrescente | ✅ v1.25.0 | `IPlayerService/GetGameAchievements/v1/` (sem API key); `AchievementsBottomSheet.kt`; fallback para destaques do `appdetails` |
| **Tempo de jogo (HowLongToBeat) — Main / Main+Sides / 100%** | ✅ opt-in beta (v1.9.0) | HLTB `api/find/init` + `api/find` (cache Room 30d) |
| Vouchers/cupons | ✅ | ITAD `games/prices/v3` (com `vouchers=true`) |
| Preço keyshop (GG.deals) com toggle global e por jogo | ✅ | GG.deals `v1/prices/by-steam-app-id/` |
| **Melhor Oferta** (loja mais barata + keyshop, com % desconto) | ✅ v1.17.0 | `resolveBestOffer()` em `BestOfferResolver.kt` — fonte única para card e share |
| **Compatibilidade Steam Deck (ProtonDB)** — tier Platinum/Gold/Silver/Bronze/Borked + contagem de reports | ✅ v1.13.0 | ProtonDB `api/v1/reports/entry/{appId}` (cache in-memory 24h) |
| **Streams ao vivo no Twitch** — contagem de canais e viewers + link ao diretório do jogo | ✅ v1.16.0 | Twitch Helix `/helix/streams` (cache 10 min) |
| **Compartilhar deal** (Share Sheet nativa do Android) — detecta keyshop corretamente | ✅ v1.12.0 / fix v1.23.0 | `ShareUtil` via `BestOffer` |
| Botão Salvar/Bookmark → My List | ✅ | `saved_games` |
| Abrir loja externa (deep link) | ✅ | `Intent.ACTION_VIEW` |
| Snapshot offline (preços do momento do salvamento) | ✅ | `saved_games.prices` (JSON) |

### 🆓 Jogos Gratuitos (`FreeGamesScreen.kt`)

| Feature | Status | Origem dos dados |
|---|---|---|
| Epic Games Store — semanais ativos | ✅ | Epic `freeGamesPromotions` |
| Catálogo Free-to-Play (top 20 por popularidade) | ✅ | FreeToGame `games?sort-by=popularity` |
| Giveaways ativos (chaves CD, beta, etc.) | ✅ | GamerPower `giveaways?type=game` |
| Pull-to-refresh | ✅ | Reload das 3 seções |
| Toque abre URL externa do giveaway | ✅ | `Intent.ACTION_VIEW` |

### 📋 Minha Lista (`MyListScreen.kt`)

| Feature | Status | Detalhes |
|---|---|---|
| Lista de jogos salvos (com snapshot offline) | ✅ | `saved_games` |
| Contador na top bar: "Lista (N)" | ✅ | — |
| Ordenar por título / preço / desconto / data adicionada | ✅ | DataStore `my_list_sort_field` |
| Direção asc/desc persistida | ✅ | DataStore `my_list_sort_direction` |
| **Alerta global** (sino na top bar) | ✅ | `PriceAlertPreferences` + `AlarmManager` |
| **Alerta por jogo** (long-click ou ícone) | ✅ | Tabela `price_alerts` |
| Tipos de alerta: percentual (%) ou preço máximo (R$) | ✅ | Enum `AlertType` |
| Filtrar lojas no alerta (ou "todas") | ✅ | Coluna `storeIds` |
| Notificação push quando alerta dispara — respeita toggle keyshop global e por jogo | ✅ / fix v1.23.2 | `PriceAlertNotifier`; `PriceAlertWorker` aplica `keyshopEnabled` + `ignoreKeyshopFromBestPrice` antes de avaliar preços |
| E-mail (SMTP via JavaMail) | ✅ | `PriceAlertNotifier` |
| WhatsApp (intent compartilhado) | ✅ | `PriceAlertNotifier` |
| Dedup de alertas (janela de 22h por jogo) | ✅ | Tabela `alert_log` |
| Toggle Grid ↔ Lista (FAB) | ✅ | DataStore `view_mode` |
| Remover jogo (long-click) | ✅ | — |

### ⚙️ Configurações (`SettingsScreen.kt`)

| Feature | Status | Detalhes |
|---|---|---|
| API Keys: ITAD (obrigatória) | ✅ | `ApiKeyCard` com Salvar + Testar |
| API Keys: GG.deals, IGDB (opcionais) | ✅ | — |
| Validação de chave (test request antes de salvar) | ✅ | `validateItadKey()` |
| Toggle global de preços keyshop | ✅ | DataStore `keyshop_enabled` |
| Toggle "Tempo de jogo (HowLongToBeat)" | ✅ opt-in default OFF (v1.9.0) | DataStore `hltb_enabled` |
| Toggle "Compatibilidade Steam Deck (ProtonDB)" | ✅ default ON (v1.13.0) | DataStore `protondb_enabled` |
| Toggle "Streams ao vivo (Twitch)" | ✅ default ON (v1.16.0) | DataStore `twitch_streams_enabled` |
| Toggle "Jogadores online (Steam)" | ✅ default ON (v1.18.0) | DataStore `steam_players_enabled` |
| **Lojas e Plataformas** — menu expansível com 8 toggles individuais: Epic, GOG, Ubisoft Connect, EA App/Origin, Battle.net, Microsoft Store, Rockstar, DRM Free | ✅ v1.20.0 (expandido v1.25.4) — **opt-out** (todas ativas por padrão) | DataStore `disabled_stores: Set<String>`; controla shop name + DRM tokens (multi-DRM via `joinToString`); inferência por publisher quando ITAD não declara DRM (keyshops não-canônicas) |
| **Credenciais IGDB / Twitch** (Client ID + Access Token com show/hide) | ✅ v1.16.0 | `IgdbCredentialsCard` → `ApiKeyDataStore` (EncryptedSharedPreferences) |
| **Cores dinâmicas (Material You)** — deriva paleta do wallpaper (Android 12+) | ✅ opt-in default OFF (v1.15.0) | DataStore `dynamic_colors_enabled`; seção oculta em API < 31 |
| **App Shortcuts** — long-press no ícone: Buscar, Grátis, Lista + último jogo salvo dinâmico | ✅ v1.14.0 | `shortcuts.xml` + `RecentGameShortcutUpdater` |
| Modo de notificação (ONCE / DAILY / CUSTOM_SCHEDULE) | ✅ | `NotificationConfigDataStore` |
| Horário (hora + minuto) | ✅ | — |
| Botão "Testar notificação" | ✅ | Dispara `PriceAlertNotifier.sendTest()` |
| Ignorar lojas keyshop específicas | ✅ | DataStore `ignored_keyshop_stores` |
| Limpar cache (preserva saved_games + alertas) | ✅ | `DatabaseCleanup` |
| Status de otimização de bateria (verifica permissão) | ✅ | `PowerManager.isIgnoringBatteryOptimizations` |
| Restart do app via ProcessPhoenix após salvar key | ✅ | `ProcessPhoenix.triggerRebirth()` |

### 🖼️ Visualizador de Mídia (`MediaViewerScreen.kt`)

| Feature | Status | Detalhes |
|---|---|---|
| Galeria fullscreen de screenshots e trailers | ✅ | Pager horizontal |
| Reprodução de vídeo (ExoPlayer / Media3) | ✅ | Suporte a DASH |
| Pinch-to-zoom em screenshots | ✅ | — |
| Botão voltar fecha a tela | ✅ | — |

---

## Features Transversais

| Feature | Estado | Onde está implementada |
|---|---|---|
| **Tema dark Material 3** | ✅ Padrão; Material You opt-in (v1.15.0) | `core/ui/theme/Theme.kt` |
| **Localização pt-BR** | ⚠️ Apenas pt-BR (strings hardcoded em Kotlin) | Ver [INTERNACIONALIZACAO.md](./design/INTERNACIONALIZACAO.md) |
| **Cache offline (Room)** | ✅ TTL de 5 min para deals, 24h para metadados | `GameRepositoryImpl` |
| **Background tasks** | ✅ AlarmManager + WorkManager + Foreground Service opcional | `:core:notifications` |
| **Boot persistence** | ✅ `BootReceiver` reagenda alarmes pós-reboot | — |
| **Backup auto Android** | ✅ Configurado em `backup_rules.xml` | — |
| **Deep links** | ✅ 6 schemes: home, game, deals, my-list, settings, free-games, price-alert | `AndroidManifest.xml` |
| **Logging** | ✅ Timber em debug, OkHttp BASIC level | `DealHunterApp.kt` |
| **LeakCanary** | ✅ Apenas em debug | `app/build.gradle.kts` |

---

## Features Removidas, Pausadas ou Pendentes

| Feature | Estado atual | Justificativa | Ação no roadmap |
|---|---|---|---|
| **Wishlist independente** | Tela placeholder (`WishlistScreen.kt` só mostra `Text("Wishlist")`) | Funcionalidade de "lista com alertas" foi consolidada em **My List**; Wishlist está reservada para integração futura com Steam Wishlist | Trilha A do [ROADMAP](./ROADMAP.md) |
| **Collection** | Tela placeholder | Reservada para importar jogos possuídos via Steam Web API (`GetOwnedGames`) | Trilha A do ROADMAP |
| **Stores (lista de lojas dedicada)** | Tela placeholder | Filtro por loja já existe dentro de Deals; tela dedicada está reservada para listagem completa com cupons ativos | Trilha A do ROADMAP |
| **Light mode** | `lightColorScheme` definido mas nunca aplicado | Decisão de produto: foco em dark | Trilha C do ROADMAP |
| **Push remoto via FCM** | `firebase-messaging-ktx` em deps mas sem código | Notificações hoje são 100% locais (AlarmManager) | Trilha D do ROADMAP |

---

## Matriz de Capacidades por API

> Útil para saber o que para de funcionar quando o usuário não configura uma chave opcional.

| Capacidade | Requer | Sem a chave |
|---|---|---|
| Ver preços, deals, histórico, ATL | **ITAD** (obrigatória) | App não funciona — banner pede chave |
| Banner de evento Steam | Steam Store (sem auth) | Banner não aparece |
| Screenshots de jogos | RAWG (opcional) | Sem screenshots — só capa |
| Trailers em vídeo + Streams ao vivo Twitch + Melhor Oferta Keyshop | IGDB / Twitch (opcional — mesmo Client ID + Token) | Sem trailers; card Twitch e keyshop não aparecem |
| Conquistas Steam (lista completa, descrições, ícones) | Steam (sem auth — `IPlayerService/GetGameAchievements/v1/`) | Fallback para até 10 destaques do `appdetails` |
| Compatibilidade Steam Deck | ProtonDB (sem auth) | Card ProtonDB não aparece |
| Preço keyshop | GG.deals (opcional) | Apenas preços oficiais |
| Free games Epic | Epic (sem auth) | Seção vazia |
| F2P / Giveaways | FreeToGame + GamerPower (sem auth) | Seções vazias |
| Score OpenCritic | OpenCritic (sem auth) | Sem nota crítica |

---

## Veja também

- [TELAS_E_FLUXOS.md](./TELAS_E_FLUXOS.md) — Mapa de navegação e fluxos completos
- [ROADMAP.md](./ROADMAP.md) — O que vem depois
- [arquitetura/ARQUITETURA.md](./arquitetura/ARQUITETURA.md) — Como tudo se conecta
