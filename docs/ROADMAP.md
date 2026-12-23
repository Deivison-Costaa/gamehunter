# Roadmap — GameHunter

> Lista priorizada de melhorias futuras. Organizada em 4 trilhas, com esforço estimado e API/recurso necessário para cada item. Use este documento como backlog para abrir issues.

**Versão atual:** `v1.25.4`
**Última atualização:** 23/05/2026

> 📋 **Como puxar um item:** siga [`WORKFLOW.md`](./WORKFLOW.md). Resumo: escolha 2-3 candidatos, alinhe escopo, abra issue + branch, implemente, valide, atualize CHANGELOG, bumpe versão (SemVer), abra PR, espere CI, merge + tag + release. Marque o item como ✅ aqui ao concluir.

---

## Sumário

- [Como Ler Este Roadmap](#como-ler-este-roadmap)
- [🚀 Quick Wins (top picks)](#-quick-wins-top-picks)
- [Trilha A — Completar Telas Placeholder](#trilha-a--completar-telas-placeholder)
- [Trilha B — Novas Integrações de APIs Gratuitas](#trilha-b--novas-integrações-de-apis-gratuitas)
- [Trilha C — Features Mobile-First Nativas](#trilha-c--features-mobile-first-nativas)
- [Trilha D — Qualidade, Infra e Crescimento](#trilha-d--qualidade-infra-e-crescimento)
- [Anti-Roadmap (descartados)](#anti-roadmap-descartados)

---

## Como Ler Este Roadmap

| Símbolo | Significado |
|---|---|
| 🟢 | Esforço baixo (≤ 1 dia) |
| 🟡 | Esforço médio (2-5 dias) |
| 🔴 | Esforço alto (1+ semana) |
| 🔥 | Quick win — alto impacto, baixo esforço |
| 💎 | Diferenciador competitivo |

> Antes de começar qualquer item, **abra uma issue** linkando para esta seção e marque-a com a label da trilha (`trilha-a`, `trilha-b`, etc.).

---

## 🚀 Quick Wins (top picks)

Os 4 itens com melhor relação esforço/impacto — comece por eles:

1. ✅ ~~**App Shortcuts dinâmicos** (Trilha C — C.1)~~ — concluído em v1.14.0
2. ✅ ~~**Material You / cores dinâmicas** (Trilha C — C.2)~~ — concluído em v1.15.0
3. ✅ ~~**Ativar ktlint + detekt** (Trilha D — D.16)~~ — concluído em v1.8.2
4. ✅ ~~**Compartilhar deal** (Trilha C — C.3)~~ — concluído em v1.12.0

> ✅ **Já concluído:** D.1 — CI/CD GitHub Actions (v1.8.1, 2026-04-27)

---

## Trilha A — Completar Telas Placeholder

> Na v1.25.22 as telas placeholder `Wishlist`, `Collection` e `Stores` foram **removidas** (junto com as tabelas `wishlist`, `deals`, `search_history` e `price_history`, migração 22→23). O que está abaixo, se vier, nasce do zero.
>
> **Nota:** A.1 (Stores funcional) foi descartada após avaliação — ver [Anti-Roadmap](#anti-roadmap-descartados).

### A.2 — Wishlist com sync Steam 🟡

**Estado:** Não existe (a tela vazia e a tabela `wishlist` foram removidas na v1.25.22)

**O que fazer:**
1. Implementar wishlist local (hoje a lista com alertas é a Minha Lista)
2. Adicionar botão "Importar Steam Wishlist" — usuário cola Steam ID
3. Fazer parsing de `https://store.steampowered.com/wishlist/profiles/{steamid}/wishlistdata/`
4. Reaproveitar `PriceAlertScheduler` para alertas

**APIs/recursos:** Steam Web API (chave já configurável); endpoint público de wishlist

**Definição de pronto:**
- Adicionar/remover jogo da wishlist via tela de detalhe
- Botão "Importar do Steam" funcional
- Alertas de preço configuráveis por item

---

### A.3 — Collection (jogos possuídos) 🟡💎

**Estado:** Placeholder

**O que fazer:**
1. Tela pede Steam ID e chave
2. Importar via `IPlayerService/GetOwnedGames/v0001/`
3. Exibir biblioteca + filtros (não jogados, recentes, por gênero)
4. **Filtro implícito em outras telas:** ocultar jogos já possuídos das listagens de deals

**APIs/recursos:** Steam Web API (chave já configurável)

**Definição de pronto:**
- Importação completa com loading
- Toggle "Ocultar jogos que já tenho" em Settings
- Cache local em Room (nova tabela `owned_games`)

---

## Trilha B — Novas Integrações de APIs Gratuitas

> Cada item adiciona uma camada de informação ao app. Todas as APIs abaixo têm tier gratuito ou são públicas. Recomendo começar pelas marcadas 🔥.

### B.1 — CheapShark (cross-check de preços US) 🟢🔥

**API:** https://apidocs.cheapshark.com/
**Endpoint:** `GET https://www.cheapshark.com/api/1.0/deals?storeID=1&upperPrice=15`
**Auth:** Nenhuma

**Valor:** Backup do ITAD para deals US. Útil para usuários que compram em chave US (Humble, GMG). Permite cross-check em caso de discrepância.

**Esforço:** 1-2 dias (criar service + DTO + integração no DealsScreen como aba "US prices")

---

### B.2 — ProtonDB (compatibilidade Steam Deck) ✅ (v1.13.0)

**Status:** Concluído em 2026-04-28. Card "Compatibilidade Steam Deck" na tela de detalhe pra jogos com `steamAppId`, mostrando o tier ProtonDB (Platinum/Gold/Silver/Bronze/Borked/Pending) com tradução PT-BR e contagem de relatórios. Toggle em Settings (default ON, opt-out — API pública oficial sem stigma "beta").

**Implementação final:** padrão das integrações existentes — `ProtonDbReport` + `ProtonTier` em `core:domain`; `ProtonDbRepositoryImpl` com cache in-memory (`ConcurrentHashMap`, TTL 24h, sem Room/migration) em `core:data`; DTO + `ProtonDbApiService` + mapper com fallback chain `tier → bestReportedTier → trendingTier` em `core:network`. Falha graciosa em 404/timeout/exception (card some). 11 testes de DTO + 6 do repo.

**Decisão de cache:** in-memory ao invés de Room. Justificativa: API ProtonDB é leve (~1KB), rápida (~200ms), pública e estável. Refetch no cold start é trivial. Pode evoluir pra Room se virar dor.

**Valor entregue:** diferenciador competitivo pra audiência Steam Deck (segmento crescente). Tira a fricção de o usuário sair do app pra consultar manualmente.

---

### B.3 — HowLongToBeat (tempo de jogo) ✅ (v1.9.0)

**Status:** Concluído em 2026-04-27 em 3 PRs incrementais — PR1 [#9](https://github.com/Deivison-Costaa/gamehunter/pull/9) (network), PR2 [#11](https://github.com/Deivison-Costaa/gamehunter/pull/11) (data) e PR3 (UI + flag opt-in).

**Implementação final:** API JSON interna `/api/find/init` + `/api/find` (descoberta via POC inspecionando os chunks Next.js do site — mais robusto que scraping HTML). Headers `User-Agent` e `Referer` obrigatórios; campo dinâmico `hpKey/hpVal` injetado no body. Match defensivo via Levenshtein (threshold 0.8) + cache Room TTL 30 dias + flag opt-in default OFF em Settings + fallback gracioso (badge esconde em qualquer falha; usuário nunca vê erro).

**Valor entregue:** card "Tempo de jogo" na tela de detalhe com Main / Main+Sides / 100% em horas, atribuição "via HLTB: {nome} · {ano}" para verificação visual da desambiguação.

---

### B.4 — GOG Free Games 🟢

**API:** `GET https://www.gog.com/games/ajax/filtered?mediaType=game&price=free`
**Auth:** Nenhuma

**Valor:** Adicionar GOG ao feed "Gratuitos" junto a Epic. Audiência de PC sem DRM aprecia.

**Esforço:** 1 dia (mais uma seção em FreeGamesScreen)

---

### B.5 — Itch.io (indies em promoção) 🟢

**API:** https://itch.io/docs/api/serverside
**Endpoint:** `GET https://itch.io/api/1/{api_key}/games/sales`
**Auth:** API key gratuita

**Valor:** Indies super-criativos, mercado complementar.

**Esforço:** 1-2 dias (UI similar ao FreeToGame)

---

### B.6 — Reddit r/GameDeals 🟡

**API:** `GET https://www.reddit.com/r/GameDeals/new.json`
**Auth:** Rate-limited, mas funciona com User-Agent customizado

**Valor:** Feed comunitário curado por humanos — bom complemento a feeds algorítmicos.

**Esforço:** 2-3 dias (parsing de `selftext`/`title` para extrair título do jogo + URL)

---

### B.7 — YouTube Data API v3 (trailers) 🟢

**API:** https://developers.google.com/youtube/v3
**Endpoint:** `GET https://www.googleapis.com/youtube/v3/search?q=hades+trailer&type=video&key=...`
**Auth:** API Key gratuita (10k req/dia)

**Valor:** Trailers oficiais quando IGDB falhar. Atualmente trailers ficam ausentes se IGDB token expirar.

**Esforço:** 1 dia (fallback no GameDetail)

---

### B.8 — Twitch Helix (streamers ao vivo) ✅ (v1.16.0)

**Status:** Concluído em 2026-04-28. Card "Ao vivo no Twitch" na tela de detalhe entre Subscriptions e All-time low, com contagem de canais + viewers totais agregados + botão "Ver no Twitch" que abre `twitch.tv/directory/category/{nome}`. Toggle em Settings (default ON, opt-out — API oficial pública).

**Implementação final:** lookup em duas etapas — `/helix/games?name={título}` resolve Twitch game id (cache in-memory 24h, raramente muda), depois `/helix/streams?game_id={id}` agrega top-100 streams (cache 10 min, volátil). Padrão idêntico ao `ProtonDbRepositoryImpl`: `ConcurrentHashMap` + `Mutex`, falha graciosa em 401/404/timeout/exceção (card some).

**Decisão de auth:** reuso direto do `IgdbAuthInterceptor` via novo OkHttpClient `@Named("twitchHelix")` — Helix exige exatamente os mesmos headers (`Client-ID` + `Authorization: Bearer`) que IGDB já injeta. Zero código novo de auth, mesma evolução de D.12 quando entrar.

**Decisão de resolução:** título → Twitch game id (não IGDB id). `Game.igdbId` foi exposto no domain pra forward-compat (já existia no `GameEntity`), mas a integração não depende disso — funciona pra qualquer jogo via match de nome em `/games?name=X`.

**Valor entregue:** sinal social complementar a ProtonDB (compatibilidade Deck) e HLTB (tempo de jogo). Cria urgência ("12 canais ao vivo · 4,2 mil assistindo") sem tirar o usuário do app pra checar Twitch manualmente.

---

### B.9 — Steam Charts (jogadores online) ✅ (v1.18.0)

**Status:** Concluído em 2026-04-28. Card "Jogadores online" na tela de detalhe pra jogos com `steamAppId`, posicionado como **3d** (logo após ProtonDB), mostrando "X mil jogando agora" + picos 24h/30d quando disponíveis. Toggle em Settings (default ON, opt-out — API oficial Steam é pública e estável).

**Implementação final:** estratégia dual-source — Steam oficial (`api.steampowered.com/ISteamUserStats/GetNumberOfCurrentPlayers/v1/`) garante "agora" (robusto, sem auth, JSON simples) + SteamCharts (`/app/{id}/chart-data.json`, não-oficial) como best-effort pros picos. `SteamPlayersRepositoryImpl` com 2 caches independentes (`ConcurrentHashMap` + `Mutex`, padrão `ProtonDbRepositoryImpl`): TTL 15min pra "agora", 6h pros picos. Falha graciosa em qualquer fonte → graceful hide.

**Decisões:**
- **Steam oficial falha** → card some (sem fallback). **Steam OK + SteamCharts falha** → card mostra só "agora", sem peaks. Atribuição "via Steam · SteamCharts" se peaks vieram, "via Steam" se só playersNow.
- **`player_count == 0`** → card não aparece (sem players ativos = sem sinal útil).
- **Posição 3d** mantém família Reviews → HLTB → ProtonDB → Steam Charts agrupada antes da Description; sequência espelha decisão visual de B.2.
- **9 testes de DTO/mapper + 7 do repositório** cobrindo happy path, falha parcial, listas curtas/vazias, entries malformadas e cache.

**Valor entregue:** sinal de popularidade ao vivo complementar a ProtonDB (compatibilidade Deck), HLTB (tempo de jogo) e Twitch (streamers ao vivo). Detecta revival de jogos antigos e dá contexto pra deals — tira a fricção de o usuário sair do app pra checar SteamCharts manualmente.

---

### B.10 — PCGamingWiki (compatibilidade, fixes) 🟡

**API:** MediaWiki — `https://www.pcgamingwiki.com/w/api.php`

**Valor:** Requisitos de sistema, fixes conhecidos, modding. Para audiência hardcore.

**Esforço:** 3-5 dias (parsing wiki é trabalhoso)

---

### B.11 — Gráfico interativo de jogadores Steam 🟡💎

**Estado:** Pendente — evolução natural da B.9 (já mergeada em v1.18.0).

**O que fazer:** Substituir o texto estático "Pico 24h / Pico 30d" do card `SteamPlayersSection` por um gráfico de linha interativo mostrando a curva de jogadores online ao longo do tempo. Toque em qualquer ponto da curva mostra tooltip com timestamp + valor formatado. Toggle 24h ↔ 30d no canto do card.

**Por que vale:** o endpoint `https://steamcharts.com/app/{id}/chart-data.json` (já consumido pela B.9 via `SteamChartsApiService`) retorna a série completa de **até 720 pontos horários** (30 dias) no formato `[[timestamp_ms, players], ...]`. Hoje o `SteamChartsMapper` extrai só o pico via `peakOfLast(window)` e descarta o resto — o dado já está sendo baixado, é só propagar até a UI.

**Decisões de design (recomendadas):**

- **Lib de gráfico:** [Vico](https://github.com/patrykandpatrick/vico) (`com.patrykandpatrick.vico:compose-m3`). Trade-off: +~200kb no APK em troca de tooltip nativo, animações Compose-first, eixos automáticos e suporte a temas Material 3. Alternativas avaliadas e descartadas: MPAndroidChart (View-based, atrito com Compose), Canvas puro (sem tooltip nativo, exigiria reimplementar interação).
- **Janela 24h:** plotar todos os 24 pontos horários — densidade boa pra um card mobile.
- **Janela 30d:** **agregar por dia** (pico ou média de cada bucket de 24h) → 30 pontos. Plotar 720 pontos crus num card pequeno fica ilegível.
- **Toggle:** chip Material 3 (`SegmentedButton` ou `FilterChip`) no header do card, "24h | 30d", default 24h.
- **Tooltip:** `MarkerComponent` do Vico mostrando "DD/MM HH:00 · X mil" (24h) ou "DD/MM · X mil" (30d).
- **Cor da linha:** azul Steam (`#66C0F4`) já usado no resto do card, com gradient fill alpha 0.3 → 0 abaixo da linha.
- **Linha de pico:** marcador horizontal tracejado no peak 30d com label "Pico" — referência visual sem precisar contar valores.
- **Loading state:** skeleton shimmer no espaço do gráfico (só os peaks textuais já vêm rápido; o gráfico depende do mesmo `chart-data.json`, então tipicamente já tá em cache no momento que a UI desenha).
- **Sem dado:** se `chart-data.json` falhou (Steam OK mas SteamCharts off), card volta ao layout textual atual ("X mil jogando agora") sem o gráfico — graceful degradation que já é o comportamento existente.

**Mudanças de código previstas:**

1. `core:domain/SteamPlayerStats` ganha `playerHistory: List<PlayerCountPoint>?` (nullable — null = SteamCharts não respondeu, mostra layout textual antigo)
2. `core:network/SteamChartsMapper` ganha `toHistory(window: Window): List<PlayerCountPoint>` mantendo `toPeak24h/30d` pra compat
3. `core:data/SteamPlayersRepositoryImpl` propaga a série no resultado (sem novo fetch — mesma chamada)
4. `feature/game-detail/SteamPlayersSection` vira composto: header + chart Vico + footer atribuição
5. Nova dep no `gradle/libs.versions.toml`: `vico-compose-m3 = "2.0.0"` (ou versão mais recente estável)
6. Tests: smoke test do mapper de história (24h → 24 pontos, 30d → 30 buckets diários), preview Compose com mock data

**Definição de pronto:**

- Card mostra gráfico Vico em vez do texto "Pico 24h: ... · Pico 30d: ..."
- Toggle 24h/30d funcional, valor padrão 24h
- Tooltip ao toque mostra timestamp + valor formatado (`12,3 mil` etc)
- Pico 30d marcado visualmente na curva
- Sem dados de história (SteamCharts off) → layout textual atual mantido como fallback
- 24h e 30d testados em jogo grande (Dota 2 → milhões), médio (Slay the Spire → ~10k), pequeno (jogo nicho → centenas)
- Performance: scroll na tela de detalhe continua suave em device mid-range (não recomputar série em cada recomposição)

**Esforço:** 2-3 dias (1d adicionar Vico + propagar série, 1d UI + tooltip + toggle, 0.5d testes/preview)

**Ref:** memória `project_pr31_b9_pending` documentou a aprovação do escopo desta feature em 2026-04-29 após review do PR #31 (B.9).

---

## Trilha C — Features Mobile-First Nativas

> Aproveitar APIs do Android para virar um app de verdade, não apenas um catálogo web.

### C.1 — App Shortcuts ✅ (v1.14.0)

**Status:** Concluído em 2026-04-28. Long-press no ícone do GameHunter abre menu com 3 atalhos estáticos (**Buscar**, **Grátis**, **Lista**) declarados em `app/src/main/res/xml/shortcuts.xml` + 1 atalho dinâmico que mostra o último jogo salvo na Minha Lista (label = título, intent = deep link pro detalhe).

**Implementação:** `RecentGameShortcutUpdater` (`@Singleton` Hilt) publica/remove dynamic shortcut via `ShortcutManagerCompat.pushDynamicShortcut`. Conectado em `DealHunterApp.onCreate()` ouvindo `MyListRepository.getSavedGames()` no `appScope`, com `distinctUntilChanged` em `(gameId, title)` pra ignorar refresh de preço. MyList vazia → remove dynamic shortcut. Ícones todos reaproveitam `@mipmap/ic_launcher` (label diferencia). Bonus: deep link `dealHunter://search` (faltava no Manifest e no NavGraph) ganhou intent-filter + `navDeepLink` no `composable(Screen.Search)`.

**Decisões:** intent dos estáticos sem `targetPackage`/`targetClass` pra funcionar tanto em release (`com.dealhunter.app`) quanto debug (`com.dealhunter.app.debug`). `pushDynamicShortcut` em vez de `setDynamicShortcuts` pra preservar reordenação implícita do Android (atalhos mais usados ficam acessíveis primeiro).

---

### C.2 — Material You (cores dinâmicas) ✅ (v1.15.0)

**Status:** Concluído em 2026-04-28. Toggle "Cores dinâmicas (Material You)" em Settings → seção "Aparência" (default OFF, opt-in). Quando ligado em Android 12+, paleta primary/secondary/surface/background do app deriva do wallpaper via `dynamicDarkColorScheme(LocalContext.current)`. Card ATL, botões, FAB e cards de seção passam a refletir o ambiente do usuário.

**Decisões de escopo:**
- Default OFF preserva identidade visual cyan/violet como padrão; usuário escolhe explicitamente em Settings
- Cores semânticas (tier ProtonDB, score Steam/OpenCritic, brand Game Pass/EA/Ubisoft+/Prime) **não mudam** — são códigos visuais, não decoração
- Light mode (C.6) continua fora de escopo; toggle ON usa `dynamicDarkColorScheme` (app segue dark-only)
- Seção "Aparência" oculta em Android <12 (toggle não teria efeito)

**Implementação:** parâmetro `dynamicColors` em `DealHunterTheme`; `MainActivity` injeta `UserPreferencesDataStore` via Hilt e propaga `getDynamicColorsEnabled()` Flow ao tema via `collectAsStateWithLifecycle`. Pattern de toggle idêntico ao do ProtonDB (v1.13.0).

---

### C.3 — Compartilhar deal ✅ (v1.12.0)

**Status:** Concluído em 2026-04-28. Botão de Compartilhar na `TopAppBar` da tela de detalhe abre o Share Sheet do Android via `ShareCompat.IntentBuilder` com texto pré-formatado pela função pura `ShareUtil.buildGameDealShareText` (em `core:ui`, testada com 4 cases unitários).

**Mensagem (template descritivo):**
```
🎮 *Hades* por R$ 19,99 na Steam (-80%)
De R$ 99,90 por R$ 19,99
🔥 Menor preço histórico — vou comprar antes que suba!

https://store.steampowered.com/app/1145360

via GameHunter
```

Variantes: sem ATL → some a linha do 🔥; sem desconto → mensagem neutra `🎮 *Title* — preço na loja`. Botão fica oculto se não houver jogo ou preços.

---

### C.4 — Widget Glance 🟡

**O que:** Widget de homescreen com top 3 deals do dia (ou wishlist do usuário). Toque deep-linka para o detalhe.

**API:** `androidx.glance:glance-appwidget`

**Esforço:** 3-5 dias (Glance ainda é "novo" — requires setup cuidadoso de remote views)

---

### C.5 — Quick Settings Tile 🟢

**O que:** Tile que abre direto em Free Games. Útil para quem checa diariamente.

**API:** `TileService`

**Esforço:** 1 dia

---

### C.6 — Light mode opt-in 🟢

**O que:** `Theme.kt` já define `lightColorScheme` mas nunca é usado. Adicionar toggle em Settings: "Tema → Dark / Light / Sistema".

**API:** Material 3 (já em deps)

**Esforço:** 1 dia (requer testar todas as telas em light)

---

### C.7 — Predictive Back (Android 14+) 🟢

**O que:** Habilitar gesto preditivo de back. Hoje volta abruptamente.

**API:** `android:enableOnBackInvokedCallback="true"` no Manifest + `BackHandler` em Compose

**Esforço:** 1-2 dias (cuidado com fluxos com state)

---

### C.8 — Baseline Profile 🟡

**O que:** Gerar perfil de inicialização que reduz cold start em ~15-30%.

**API:** `androidx.benchmark:benchmark-macro-junit4` + módulo `:benchmark`

**Esforço:** 2-3 dias

---

### C.9 — In-app reviews (Play Store) 🟢

**O que:** Pedir avaliação após N usos sem sair do app.

**API:** Play Core `ReviewManager`

**Esforço:** 4 horas

---

### C.10 — Wear OS companion 🔴💎

**O que:** App watch que mostra alertas de preço e top deals. Cool mas escopo grande.

**API:** Wear Compose

**Esforço:** 2-3 semanas

---

### C.11 — Onboarding inicial 🟡

**O que:** Wizard de 3 telas: 1) explica o app, 2) pede ITAD key (com tutorial visual de onde pegar), 3) configura primeiro alerta. Reduz fricção do "API key obrigatória".

**Esforço:** 3-5 dias (UI + lógica de "primeiro uso")

---

### C.12 — Calendário de Eventos de Promoção 🟡🔥💎

**Status:** PR1 e PR2 concluídas em 2026-04-28 (v1.10.0 e v1.11.0). Tela com cache Room + fetch remoto via raw.githubusercontent já funciona ponta-a-ponta. PR3 (polimento visual: countdown badges, pull-to-refresh, deep link do banner do frontpage) ainda pendente.

**O que:** Ícone de calendário na `TopAppBar` da Home (ao lado de `Settings`) → abre tela `EventsScreen` com lista cronológica dos eventos sazonais da Steam (Spring/Summer/Autumn/Winter Sale, Steam Next Fest, themed fests como Cyberpunk Fest, Deckbuilders Fest, etc).

**Por que:** Hoje só sabemos o evento corrente via banner do frontpage (já scrapeado). O usuário não tem visibilidade dos próximos — o que mata a tese do "guarde pra comprar na Summer Sale". Calendário transforma o app em ferramenta de planejamento de compra, não só catálogo.

**UX recomendada:**
- Lista cronológica (não grade-de-mês — overkill pra ~30 eventos/ano)
- 3 seções: **Em andamento** (status 🟢) · **Próximos** (status ⏳) · **Recentes** (status ✅, últimos 30d)
- Card por evento: emoji do tipo, nome, range de datas, badge "Começa em Xd" / "Termina em Xd"
- Sales principais (Summer/Winter) destacados com cor primária

**Estratégia de dados (recomendada — Cenário 3 / "Remote JSON"):**

1. **JSON embarcado** em `feature/events/src/main/assets/sale_calendar.json` (fallback sempre disponível, offline-first)
2. **JSON remoto** num **Gist público** (`gist.githubusercontent.com/Deivison-Costaa/80395fda22c8785311057c9d62a8c1d8/raw/sale_calendar.json`) — desacoplado do repo (que é privado) pra ficar acessível sem auth
3. App busca o remoto no startup com TTL de 24h em Room (`event_calendar_cache`); falha → usa o embarcado
4. **Sem WorkManager nem scraping em runtime** — mantém superfície de risco baixa

**Schema do JSON:**
```json
{
  "version": "2026.04",
  "lastUpdated": "2026-04-28",
  "source": "https://steamcommunity.com/sharedfiles/filedetails/?id=3551619192",
  "events": [
    {
      "id": "summer-sale-2026",
      "name": "Summer Sale 2026",
      "type": "MAJOR_SALE",
      "platform": "STEAM",
      "startDate": "2026-06-25T18:00:00Z",
      "endDate": "2026-07-09T18:00:00Z",
      "emoji": "☀️",
      "isMajor": true
    }
  ]
}
```

`type`: `MAJOR_SALE` | `THEMED_FEST` | `NEXT_FEST` | `SPECIAL_EVENT` | `CULTURAL` (Lunar New Year)

**Fonte de dados oficial:** Steam Community Guide [#3551619192](https://steamcommunity.com/sharedfiles/filedetails/?id=3551619192) — mantida pela comunidade, baseada nos anúncios semestrais oficiais do Steamworks. Já validado em scraping (HTML estático, sem auth, markup `bb_table` parseável). **Não scrapear em runtime** — é fonte de referência humana, popularizada manualmente no JSON do repo.

**APIs/recursos:** Nenhuma nova API externa. Reusa `OkHttpClient` para baixar o JSON de raw.githubusercontent.com.

**Esforço:** 2-3 dias divididos em 3 PRs:
- ✅ **PR1** (concluída em v1.10.0) — JSON estático em `assets/` + parse + UI básica + ícone na TopAppBar
- ✅ **PR2** (concluída em v1.11.0) — Cache Room + fetch do JSON remoto com TTL 24h e fallback
- **PR3** (4-6h) — Polimento: countdown badges, pull-to-refresh, deep link do banner do frontpage para o calendário, contraste de sales principais

**Definição de pronto:**
- [x] Ícone calendário visível na Home, abre `EventsScreen` (PR1)
- [x] Lista exibe ≥30 eventos cobrindo o ano corrente (PR1 — 30 eventos de 2026 embarcados)
- [x] Estados "em andamento" / "próximos" / "recentes" funcionam baseados em `now()` (PR1)
- [x] App offline → carrega do JSON embarcado (smoke test: airplane mode + clean install) (PR1)
- [x] App online → atualiza do JSON remoto e salva em Room (smoke test: editar `docs/data/sale_calendar.json` e ver app atualizar dentro de 24h) (PR2)

#### 📋 Manutenção (CRÍTICO ler antes de mergear)

**O calendário precisa ser atualizado manualmente.** Não há scraping em runtime — a robustez vem de aceitar update humano com cadência baixa.

**Cadência:**
- **Mensal (~5-10 min):** sincronizar com a guide-fonte. Valve anuncia eventos novos em lotes; a comunidade adiciona à guide ~uma vez por mês.
- **Semestral (~15 min):** quando Valve publica anúncio Steamworks de novo semestre (geralmente jan e jul), revisar todas as datas — Valve às vezes ajusta ±1 dia até última hora.
- **Anual (~30 min):** virada de ano. Verificar se a guide-fonte ainda está sendo mantida; senão, procurar guide ativa do novo ano (ex: ano que vem buscar `Steam 2027 sale dates` em [steamcommunity.com/sharedfiles](https://steamcommunity.com/workshop/browse/?appid=765)). Atualizar campo `source` no JSON.

**Procedimento de atualização:**
1. Abrir [a guide-fonte](https://steamcommunity.com/sharedfiles/filedetails/?id=3551619192) (ver campo `source` no JSON pra ID atual)
2. Abrir o [gist canônico](https://gist.github.com/Deivison-Costaa/80395fda22c8785311057c9d62a8c1d8) e clicar em **Edit**
3. Comparar tabela `📅 Official Steam Sale Dates` com o JSON do gist
4. Adicionar entradas novas, ajustar datas se mudou, manter ordem cronológica
5. Bumpar `version` (ex: `2026.04` → `2026.05`) e `lastUpdated`
6. Salvar a edição (não precisa PR, não precisa repo — é só editar o gist)
7. Usuários recebem update automaticamente em ≤24h via fetch do `gist.githubusercontent.com` — **sem release de app**

> ⚠️ **Não fazer:** sincronizar o asset embarcado (`feature/events/src/main/assets/sale_calendar.json`) a cada update do gist — isso exigiria release nova e desfaz o ganho. O embarcado é só o fallback inicial; deixa ele drift naturalmente e atualiza apenas em releases já planejados.

**Sinais de quebra (monitorar):**
- Guide-fonte sem atualização há > 60 dias → procurar nova guide
- Issue/PR aberto reportando "calendário desatualizado" → priorizar update mensal
- (Futuro, se virar dor) Workflow GitHub Actions que abre issue automaticamente se `lastUpdated` no `master` ficar > 35 dias velho

**Fora de escopo:**
- Calendários de PSN/Xbox/GOG/Epic/Itch (sem fonte estruturada equivalente — adicionar só sob demanda)
- Notificações push de "começa em 3 dias" (depende de D.3 — push remoto via FCM)
- Sync com Google Calendar / `.ics` export (escopo grande, poucos casos de uso)
- Scraping em runtime da guide (frágil, ganho marginal sobre update manual mensal)

---

## Trilha D — Qualidade, Infra e Crescimento

> Sem essas, o projeto não escala (nem em código, nem em base de usuários).

### D.1 — CI/CD GitHub Actions ✅ (v1.8.1)

**Status:** Concluído em 2026-04-27. Workflow em `.github/workflows/ci.yml` rodando `testDebugUnitTest` + `assembleDebug` em cada PR e push para master. Templates de PR e issue adicionados em `.github/`.

**Próximo passo relacionado:** ✅ D.16 concluído em v1.8.2; ver D.17 para reativar regras opinativas.

---

### D.2 — Cobertura de testes (unit + integration) 🔴

**O que:** Sair de 0% para 50%+. Toda a infra (MockK, Turbine, JUnit5, coroutines-test) já está em deps.

**Prioridade:** `core:domain` → `core:network` (mappers) → `core:data` (repositories) → ViewModels

**Meta:** 60% em core, 40% em features

**Esforço:** 2-3 semanas distribuídas

---

### D.3 — Push remoto via FCM 🟡💎

**O que:** `firebase-messaging-ktx` está em deps mas sem código. Permitiria notificar drops globais sem AlarmManager local — funciona mesmo com bateria otimizada.

**Custo:** Cloud Functions free tier (Spark plan da Firebase)

**Esforço:** 5-7 dias (backend mínimo + integração no app)

---

### D.4 — i18n (en + es) 🔴

**O que:** Extrair todas as strings hardcoded para `strings.xml` e adicionar `values-en/`, `values-es/`. Veja [`design/INTERNACIONALIZACAO.md`](./design/INTERNACIONALIZACAO.md).

**Esforço:** 2-3 semanas

---

### D.5 — Acessibilidade (auditoria + correções) 🟡

**O que:** Rodar Accessibility Scanner em cada tela, adicionar `contentDescription` faltando, garantir contraste, testar com TalkBack.

**Veja:** [`design/ACESSIBILIDADE.md`](./design/ACESSIBILIDADE.md)

**Esforço:** 1-2 semanas

---

### D.6 — Crash reporting (Crashlytics) 🟢

**O que:** Ativar Firebase Crashlytics. Já há google-services plugin configurado.

**Esforço:** 4 horas

---

### D.7 — Analytics opt-in 🟢

**O que:** Firebase Analytics ou alternativas focadas em privacidade (Plausible). **Sempre opt-in** para não comprometer a política de privacidade.

**Esforço:** 1 dia

---

### D.8 — Backup automático (validar) 🟢

**O que:** Já há `backup_rules.xml`. Auditar se está realmente excluindo `dealhunter_api_keys`. Testar restore em device limpo.

**Esforço:** 4-6 horas

---

### D.9 — Modo offline mais robusto 🟡

**O que:** Snackbar "Sem conexão" quando offline. Indicador "última atualização há Xh" em cards. Ícone de "snapshot" em vez de "ao vivo".

**Esforço:** 3-5 dias

---

### D.10 — Recomendações personalizadas (sem ML) 🟡

**O que:** Com base nos gêneros dos jogos da MyList, mostrar seção "Você pode gostar" na Home. Cálculo local (similaridade Jaccard sobre tags).

**Esforço:** 3-5 dias

---

### D.11 — Migrações Room versionadas 🟢

**O que:** Hoje `exportSchema = false`. Habilitar para versionar schemas no repo (`schemas/`).

**Esforço:** 4 horas + 1 dia escrevendo migrations passadas

---

### D.12 — Renovação automática do token IGDB 🟢

**O que:** Hoje o token expira (~60 dias) e o usuário precisa regerar manualmente. Implementar renovação OAuth Client Credentials no `IgdbAuthInterceptor` ao detectar 401.

**Esforço:** 1-2 dias

---

### D.13 — App Bundle (AAB) e release na Play Store 🟡

**O que:** Atualmente o app só foi testado em debug. Documentar e executar primeiro release na Play Store usando AAB. Inclui Data Safety form (já preparado em [`seguranca/PRIVACIDADE.md`](./seguranca/PRIVACIDADE.md)).

**Esforço:** 3-5 dias (signing + criação de assets de loja + screenshots + descrição)

---

### D.14 — Backup/Export manual (formato `.gh`) 🟡

> **Atendido em parte na v1.25.21:** Configurações → "Backup dos seus dados" exporta e importa Minha Lista, notas, tags e alertas num JSON versionado (`"app": "gamehunter"`, `"version": 1`) pelo seletor de arquivos. **Não** leva chaves de API nem preferências (decisão da revisão: segredo fora do arquivo). Importar só adiciona.

**O que:** Botão em Settings: "Exportar dados" → gera arquivo `meu-backup.gh` (JSON estruturado com extensão própria) que o usuário salva no Drive/Files. Também: botão "Importar de `.gh`" que lê o arquivo e restaura tudo. Cuida dos casos de troca de dispositivo sem backup automático.

**O que entra no `.gh`:**
- **Lista pessoal** (`my_list`): jogos salvos pelo usuário com seus alertas de preço configurados
- **Wishlist** (`wishlist`)
- **Coleção** (importada do Steam, quando A.3 entrar)
- **Chaves de API** (`dealhunter_api_keys`): ITAD, Steam Web API, IGDB OAuth — para o usuário não precisar reconfigurar tudo no novo aparelho
- **Preferências** (`UserPreferencesDataStore`): tema, viewMode, lojas keyshop ignoradas, jogos ignorados em alerta, etc.

**Schema do arquivo:**
```json
{
  "schemaVersion": 1,
  "app": "gamehunter",
  "exportedAt": "2026-04-27T18:30:00Z",
  "appVersion": "1.9.0",
  "data": { "myList": [...], "wishlist": [...], "apiKeys": {...}, "preferences": {...} }
}
```

**Segurança das chaves de API (decisão de design pendente):**
- As chaves vivem hoje em DataStore criptografado e estão excluídas do Auto Backup (`backup_rules.xml`)
- Exportá-las em plain text num `.gh` re-introduz o vetor de exposição. Opções: (a) cifrar o arquivo inteiro com uma senha que o usuário define no momento da exportação (passphrase-based AES-GCM); (b) tornar o export de chaves um toggle opt-in com warning explícito; (c) ambas — recomendado
- Definir antes de implementar; refletir no doc `seguranca/PRIVACIDADE.md`

**Integração nativa:**
- Registrar MIME type `application/vnd.gamehunter+json` para extensão `.gh` no `AndroidManifest.xml`
- Intent filter `ACTION_VIEW` em arquivos `.gh` → app abre direto no fluxo de import
- Usar Storage Access Framework (`ACTION_CREATE_DOCUMENT` / `ACTION_OPEN_DOCUMENT`) para escolher local

**Definição de pronto:**
- Exportar gera `.gh` válido e legível
- Importar restaura tudo (com migração se `schemaVersion` for menor que a corrente)
- Chaves de API tratadas com a estratégia de segurança escolhida
- Smoke test: exportar → desinstalar → reinstalar → importar → estado idêntico

**Esforço:** 2-3 dias (a + b da segurança); +1 dia para intent filter `.gh`

---

### D.15 — Documentação OpenAPI das APIs externas 🟢

**O que:** Gerar specs OpenAPI das APIs consumidas e adicionar a `docs/api/`. Útil para mockar em testes.

**Esforço:** 2-3 dias

---

### D.16 — Ativar ktlint + detekt no build ✅

**Implementado em v1.8.2 ([PR #4](https://github.com/Deivison-Costaa/gamehunter/pull/4)):**

- Plugins ktlint (12.1.2, com runtime ktlint 1.4.1) e detekt (1.23.7) aplicados via `subprojects { }` no `build.gradle.kts` raiz
- Config detekt em `config/detekt/detekt.yml` (herda defaults + ajusta thresholds e desabilita regras barulhentas como `MagicNumber` e `TooManyFunctions`)
- `.editorconfig` na raiz com convenções de estilo + 4 regras opinativas do ktlint desativadas (ver D.17)
- Baselines do detekt por módulo (`<module>/detekt-baseline.xml`) para issues legados
- CI atualizado com steps `ktlintCheck` e `detekt` antes de `assembleDebug`

---

### D.17 — Reativar regras opinativas do ktlint 🟢

**Estado:** No PR de ativação (D.16), as 4 regras a seguir foram **temporariamente desativadas** no `.editorconfig` para evitar refactor massivo do legado:

- `ktlint_standard_multiline-expression-wrapping`
- `ktlint_standard_discouraged-comment-location`
- `ktlint_standard_property-naming`
- `ktlint_standard_max-line-length`

**O que fazer:** reativar uma de cada vez, corrigindo violações em PR separado por regra. Ordem sugerida (menos invasiva → mais): `max-line-length` → `property-naming` → `discouraged-comment-location` → `multiline-expression-wrapping`.

**Esforço:** 1-2h por regra.

---

## Anti-Roadmap (descartados)

Ideias avaliadas e **não recomendadas** — para constar:

| Ideia | Por que não |
|---|---|
| **Login social (Google/Apple)** | Quebra a promessa "tudo local"; aumenta superfície de ataque sem ganho real |
| **Loja própria/afiliados** | Conflito de interesse com posicionamento "neutro"; complexidade legal |
| **Android Auto** | Casos de uso não mapeados (você compra jogo dirigindo?) |
| **Recomendação ML on-device** | Modelo > 5MB; ganho marginal sobre filtro por gênero |
| **TV / Chromecast** | Apple Pencil de problema |
| **Ads / monetização** | Quebra a relação de confiança; comunidade open-source perderia interesse |
| **Backend próprio para sync entre devices** | Custo de manutenção alto; preferir backup via Drive |
| **A.1 — Stores funcional (tela dedicada de lojas)** | Filtro por loja já existe em Deals via `FilterBottomSheet` — uma tela dedicada seria atalho UX, não nova capacidade. Além disso, "melhores promoções da Steam" inclui keyshops (chaves Steam revendidas pela GG.deals) por design; o `enrichWithKeyshop` no feed de Deals filtrado é intencional, não bug. Avaliado e descartado em 2026-04-27 após implementação preliminar |

---

## Veja também

- [CHANGELOG.md](./CHANGELOG.md) — Histórico do que foi feito
- [FEATURES.md](./FEATURES.md) — O que já existe
- [CONTRIBUTING.md](./CONTRIBUTING.md) — Como pegar um item e contribuir
- [arquitetura/ARQUITETURA.md](./arquitetura/ARQUITETURA.md) — Para entender onde encaixar cada melhoria
