# Changelog — GameHunter

> Todas as mudanças relevantes neste sistema são documentadas aqui.  
> O formato segue [Keep a Changelog](https://keepachangelog.com/pt-BR/1.0.0/) e o versionamento segue [Semantic Versioning](https://semver.org/lang/pt-BR/).

---

## Tipos de mudança

- **Adicionado** — Novas funcionalidades
- **Alterado** — Mudanças em funcionalidades existentes
- **Corrigido** — Correções de bugs

---

## [v1.18.0] — 2026-04-29

### Adicionado
- **Steam — jogadores online** (item B.9 do ROADMAP 🟢): card "Jogadores online" na tela de detalhe pra jogos com `steamAppId`, mostrando "X mil jogando agora" + picos 24h/30d (best-effort). Slotado como **3d**, logo após `ProtonDbSection` — mantém família Reviews → HLTB → ProtonDB → Steam Charts agrupada antes da Description.
- **Toggle "Jogadores online (Steam)" em Settings**: default **ON** (opt-out, padrão ProtonDB/Twitch). API oficial Steam é estável e pública; toggle desligado pula ambas as chamadas de rede.
- **Estratégia dual-source**: Steam oficial (`api.steampowered.com/ISteamUserStats/GetNumberOfCurrentPlayers/v1/`) garante "agora" — robusto, sem auth, JSON simples. SteamCharts.com (`/app/{id}/chart-data.json`, não-oficial) entra como best-effort pros picos. Se Steam oficial falhar → card some. Se Steam OK + SteamCharts falhar → card mostra só "agora".

### Implementação
- **Cache duplo**: `nowCache` TTL **15 min** (volátil, mas API oficial não vale bater forte) + `peaksCache` TTL **6 h** (data hourly muda devagar). `ConcurrentHashMap` + `Mutex` no padrão `ProtonDbRepositoryImpl`.
- **Falha graciosa**: 4xx/5xx/timeout/exceção em qualquer fonte → graceful hide (card some). `result != 1` no payload oficial também retorna null. Jogo com `player_count == 0` não mostra card (decisão de design).
- **Testes**: 9 do DTO/mapper (`SteamPlayersDtoParseTest`) cobrindo parse com defaults, peaks com janelas, fallback pra lista curta, listas vazias e entradas malformadas. 7 do repositório (`SteamPlayersRepositoryImplTest`) cobrindo happy path, falha parcial do steamcharts, `player_count = 0`, `result != 1`, cache hit, 404 sem cache negativo.

### Alterado
- ROADMAP marca **B.9** como ✅ concluído e atualiza "Versão atual" pra v1.18.0.
- Adicionada entrada **B.11 — Gráfico interativo de jogadores Steam** no ROADMAP (próxima evolução natural da B.9, reaproveita série temporal já baixada do `chart-data.json`).
- `versionCode` 16 → 17, `versionName` 1.17.0 → 1.18.0 (resolução de colisão com a v1.17.0 já publicada em master pelo card "Melhor Oferta").

---

## [v1.17.0] — 2026-04-29

### Adicionado
- **Card "Melhor Oferta"** na tela de detalhe, posicionado entre "Ao vivo no Twitch" e "Mínimo Histórico". Exibe a oferta mais barata entre todas as lojas oficiais e, quando habilitado, keyshops — com preço formatado, nome da loja e percentual de desconto sobre o preço regular. A guarda externa garante que o card só aparece quando há pelo menos uma fonte de preço utilizável, eliminando gap visual silencioso.

### Corrigido
- **Badge de desconto (–X%)** nos cards de jogos estava invisível em capas claras por usar fundo verde translúcido. Substituído por fundo preto sólido com texto verde, garantindo contraste em qualquer capa.
- **Card de credenciais IGDB / Twitch** em Configurações agora inicia sempre recolhido, independente do status da chave. Antes abria expandido automaticamente quando a chave não estava configurada, poluindo o layout ao entrar em Settings.
- **Resiliência da tela de detalhe**: chamadas a `getAllTimeLow`, `getPriceHistory`, `getTimes` (HLTB), `getReport` (ProtonDB) e `getStreamsSummary` (Twitch) agora são isoladas por `runCatching`. Falha em qualquer dessas APIs secundárias não exibe mais "Erro ao carregar" na tela inteira — o jogo continua abrindo normalmente, apenas a seção afetada fica ausente.

### Alterado
- Descrição do toggle HLTB em Configurações simplificada; removida tag "(beta)".
- `versionCode` 15 → 16, `versionName` 1.14.0 → 1.17.0 (regressão anterior corrigida — build.gradle.kts estava em 1.14.0 enquanto o CHANGELOG já registrava 1.16.0).

---

## [v1.16.0] — 2026-04-28

### Adicionado
- **Twitch Helix — streamers ao vivo** (item B.8 do ROADMAP 🟢💎): card "Ao vivo no Twitch" na tela de detalhe do jogo, mostrando contagem de canais e viewers totais agregados, com botão "Ver no Twitch" que abre o diretório do jogo (`twitch.tv/directory/category/{nome}`). Slotado entre Subscriptions e All-time low.
- **Toggle "Streams ao vivo (Twitch)" em Settings**: default **ON** (opt-out, padrão ProtonDB). API oficial pública e estável; card faz graceful hide quando não há streams, então não polui visualmente. Toggle desligado pula a chamada de rede.
- **Reuso de OAuth**: `IgdbAuthInterceptor` é compartilhado com a Twitch Helix via novo OkHttpClient `@Named("twitchHelix")` — Helix exige exatamente os mesmos headers (`Client-ID` + `Authorization: Bearer`) que IGDB já injeta, então zero código novo de auth.
- **Card "IGDB / Twitch" em Settings → Chaves de API**: input de Client ID + Access Token (mascarado, com toggle de mostrar/ocultar), botões "Salvar" e "Testar" (testa via `/helix/games?name=Hades`), link "Como obter →" abrindo `dev.twitch.tv/console/apps`. A infra de auth IGDB existia em `core:data` mas faltava UI pra inserir as credenciais — sem isso, B.8 não funcionava no device.

### Alterado
- `Game` ganha campo `igdbId: Int?` no domain (já existia em `GameEntity`, agora exposto em `toDomain()`). Forward-compat para integrações futuras com IGDB.
- ROADMAP marca **B.8** como ✅ concluído e atualiza "Versão atual" pra v1.16.0.

### Implementação
- **Estratégia de resolução**: lookup em duas etapas — `/helix/games?name={título}` resolve o Twitch game id (cache 24h, raramente muda), depois `/helix/streams?game_id={id}` agrega top-100 streams (cache **10 min**, volátil). Repositório com `ConcurrentHashMap` + `Mutex` por chave (padrão `ProtonDbRepositoryImpl`).
- **Falha graciosa**: 401 (auth ausente/expirada), 404, timeout ou exceção → repositório retorna `null` → card some. Usuário nunca vê erro relacionado a Twitch.
- **Testes**: 8 do DTO/mapper (`TwitchHelixDtoParseTest`) cobrindo parse snake_case, agregação de viewers, fallback de `gameName`. 9 do repositório (`TwitchRepositoryImplTest`) cobrindo cache hit/miss, 401 no `/games`, 404 no `/streams` (não cacheia), exceções de rede e case-insensitivity da chave de cache.

---

## [v1.15.0] — 2026-04-28

### Adicionado
- **Cores dinâmicas (Material You)** (item C.2 do ROADMAP, Top Pick 🔥): toggle "Cores dinâmicas (Material You)" em Settings → seção "Aparência". Quando ligado em Android 12+ (API 31+), a paleta primary/secondary/surface/background do app deriva do wallpaper do sistema via `dynamicDarkColorScheme(context)`. Botões, FAB, cards de seção e o card ATL "menor preço histórico" passam a refletir o ambiente do usuário.
- **Default opt-in (OFF)**: identidade visual atual (cyan `#00E5C8` + violet `#7B61FF` em fundo navy) preservada como padrão. Usuário ativa explicitamente em Settings se quiser personalização.
- Toggle oculto em Android <12 — a seção "Aparência" inteira só aparece a partir de API 31 (`Build.VERSION.SDK_INT >= S`), evitando confusão "ativei e nada mudou".

### Alterado
- `DealHunterTheme` ganha parâmetro `dynamicColors: Boolean = false`; `MainActivity` injeta `UserPreferencesDataStore` via Hilt e propaga `getDynamicColorsEnabled()` Flow para o tema via `collectAsStateWithLifecycle`.
- ROADMAP marca **C.2** como concluído e atualiza Versão atual pra v1.15.0; Quick Wins remove o item.

### Não alterado (decisão de escopo)
- Cores semânticas continuam fixas em ambos os modos: tier ProtonDB (Platinum/Gold/Silver/Bronze/Borked), score Steam/OpenCritic, brand Game Pass / EA Play / Ubisoft+ / Prime Gaming. São códigos visuais, não decoração — não devem mudar com o wallpaper.
- Light mode (C.6) continua fora de escopo; quando dynamic está ON, app usa a variante `dynamicDarkColorScheme` (segue dark-only por enquanto).

---

## [v1.14.0] — 2026-04-28

### Adicionado
- **App Shortcuts** (item C.1 do ROADMAP, Top Pick #1 🔥): long-press no ícone do GameHunter no launcher abre menu com 4 atalhos rápidos. Três fixos — **Buscar**, **Grátis**, **Lista** — declarados em `app/src/main/res/xml/shortcuts.xml` e cabeados via deep link (`dealHunter://search`, `dealHunter://free-games`, `dealHunter://my-list`). Mais um dinâmico que mostra o último jogo salvo na Minha Lista (label = título do jogo, intent = `dealHunter://game/{gameId}`).
- **`RecentGameShortcutUpdater`** (`app/.../shortcuts/`): `@Singleton` Hilt que publica/remove o atalho dinâmico via `ShortcutManagerCompat.pushDynamicShortcut`. Conectado em `DealHunterApp.onCreate()` ouvindo `MyListRepository.getSavedGames()` no `appScope`. `distinctUntilChanged` em `(gameId, title)` filtra refresh de preço pra não republicar atalho à toa. MyList vazia → remove dynamic, só os 3 estáticos ficam visíveis.
- **Deep link `dealHunter://search`** (faltava): novo `<intent-filter>` no `MainActivity` no Manifest + `navDeepLink` no `composable(Screen.Search)`. Agora a tela de busca é alcançável por URI igual as outras telas principais.

### Alterado
- ROADMAP marca **C.1** como concluído e atualiza Versão atual pra v1.14.0; Quick Wins remove o item.

---

## [v1.13.0] — 2026-04-28

### Adicionado
- **Compatibilidade Steam Deck via ProtonDB** (item B.2 do ROADMAP, 💎 diferenciador): novo card "Compatibilidade Steam Deck" na tela de detalhe pra jogos do Steam, com tier ProtonDB (Platinum / Gold / Silver / Bronze / Borked / Pending) traduzido para PT-BR ("Roda perfeitamente / bem / OK / com problemas / Não roda / Sem reports suficientes") e contagem de relatórios da comunidade. Cor do card varia por tier.
- **Toggle "Compatibilidade Steam Deck (ProtonDB)" em Settings** (default ON): permite desativar a integração para usuários que não rodam jogos no Linux/Steam Deck.
- **Camada de dados ProtonDB seguindo o padrão das integrações existentes**: `ProtonDbReport` + `ProtonTier` em `core:domain`; `ProtonDbRepositoryImpl` com cache in-memory (`ConcurrentHashMap`, TTL 24h) em `core:data`; DTO + `ProtonDbApiService` Retrofit + mapper em `core:network`. Sem auth, sem rate limit, sem migration de schema (cache volátil suficiente — refetch no cold start é trivial).
- **Mapper resiliente** com fallback chain `tier → bestReportedTier → trendingTier`: se o campo principal mudar de formato, o app continua mostrando o tier mais autoritativo disponível em vez de cair em silêncio.
- **Testes unitários** (`core:network` + `core:data`): 11 cases de parse de DTO cobrindo os 6 tiers + payload mínimo + fallback chain + total negativo, e 6 cases do repositório cobrindo cache hit/miss, 404 (sem cache negativo), exception sem cache, tier desconhecido e fallback do mapper.
- **Falha graciosa**: 404 / timeout / exception → card simplesmente não aparece na tela. Usuário nunca vê erro de ProtonDB.

### Alterado
- ROADMAP marca **B.2** como concluído com link pra PR e atualiza versão atual pra v1.13.0.

---

## [v1.12.0] — 2026-04-28

### Adicionado
- **Compartilhar deal** (item C.3 do ROADMAP, Quick Win 🔥): novo botão de Compartilhar na `TopAppBar` da tela de detalhe que abre o Share Sheet do Android com texto pré-formatado da oferta. Mensagem inclui título, preço atual, desconto, loja, linha "De X por Y", URL da melhor oferta e linha "🔥 Menor preço histórico — vou comprar antes que suba!" quando a oferta estiver no mínimo histórico (flag ITAD `H`/`N` ou `current ≤ allTimeLow.price`).
- Variante neutra para jogos sem desconto: `🎮 *Title* — preço na loja` (sem De/Por, sem ATL).
- Ícone só aparece quando há jogo carregado e ao menos uma oferta — em loading/erro/sem preços fica oculto.
- 4 testes unitários em `core:ui` cobrindo ATL com flag, desconto sem ATL, sem desconto e moeda USD.

### Alterado
- ROADMAP marca **C.3** como concluído com link pra PR.

---

## [v1.11.1] — 2026-04-28

### Corrigido
- **Endpoint remoto do calendário de promoções** (correção da PR2 do C.12): `SaleCalendarApiService` agora aponta para um Gist público (`gist.githubusercontent.com/Deivison-Costaa/80395fda22c8785311057c9d62a8c1d8/raw/sale_calendar.json`) em vez de `raw.githubusercontent.com/.../master/docs/data/sale_calendar.json`. A URL anterior assumia repo público, mas o repo é privado — fetch retornava 404 silencioso e o app caía no fallback embarcado em todas as chamadas. Como Gists podem ser públicos independentemente da visibilidade do repo, a tese da PR2 ("editar JSON = update em 24h sem release") agora funciona como planejado.
- **Calendário sincronizado com a guide-fonte real** (commit `23da1d4` em master, sem versão própria por ser pure-data): substituído conjunto de eventos fabricados (Survival Crafting Fest, Going Rogue Fest, etc.) por dados reais extraídos da guide Steamworks #3551619192, cobrindo Winter Sale 2025 → Winter Sale 2026/27. Notavelmente: Autumn Sale 2026 corrigido para 1-8/10 (estava 24/11-1/12), Cyberpunk Fest movido para ago (estava em dez), e adicionados eventos reais omitidos (Detective Fest, Board Game Fest, Tower Defense Fest, Medieval Fest, Ocean Fest, etc.).

### Removido
- `docs/data/sale_calendar.json` — substituído pelo gist como fonte canônica de hot-update. Repo deixa de ter mirror; humano edita o gist diretamente via GitHub UI quando precisa atualizar o calendário.

### Alterado
- ROADMAP atualiza o "Procedimento de atualização" do C.12 para refletir que o hot endpoint é o gist (não mais um arquivo no repo). O passo "commit em master" desaparece — agora é "editar gist".

---

## [v1.11.0] — 2026-04-28

### Adicionado
- **Calendário de Promoções com cache + fetch remoto** (item C.12 do ROADMAP — PR2 de 3): a tela `EventsScreen` agora se atualiza automaticamente sem precisar de release de app. Fluxo: cache local fresco (TTL 24h) → fetch do JSON em [`docs/data/sale_calendar.json`](https://raw.githubusercontent.com/Deivison-Costaa/gamehunter/master/docs/data/sale_calendar.json) e escrita no cache → cache stale em caso de falha de rede → JSON embarcado como último recurso
- **Migration Room 7→8** cria tabela `event_calendar_cache` (cacheKey + payload JSON + fetchedAt). Schema mantido propositalmente plano: o payload é o JSON cru, então futuras adições de campos no JSON não exigem nova migration
- **Endpoint público em `docs/data/sale_calendar.json`** servido via `raw.githubusercontent.com` — atualizar o calendário agora é um commit em `master`, sem novo APK
- **Camada de dados refatorada pra seguir o padrão HLTB do projeto**: interface `EventCalendarRepository` em `core:domain`; impl em `core:data` (cache + network + fallback); DTOs + `SaleCalendarApiService` Retrofit + mapper em `core:network`; `feature:events` agora só tem UI/ViewModel
- **4 testes unitários do repositório** (`core:data/src/test/`): cache fresco bypassa rede, cache miss escreve cache novo, cache expirado refresca, falha de rede com cache stale serve o stale

### Alterado
- ROADMAP marca **C.12 (PR2)** como concluído com link pra PR
- `BANCO_DE_DADOS.md`: adiciona `event_calendar_cache` (versão 8 do schema)
- `feature:events` perde o plugin `kotlinx-serialization` (não parseia mais JSON diretamente)

> ⚠️ PR3 (countdown badges, pull-to-refresh, deep link do banner do frontpage e mais polimento visual) ainda pendente.

---

## [v1.10.0] — 2026-04-28

### Adicionado
- **Calendário de Eventos de Promoção** (item C.12 do ROADMAP — PR1 de 3): novo ícone de calendário na `TopAppBar` da Home (à esquerda de Configurações) que abre `EventsScreen` com lista cronológica dos eventos sazonais da Steam — Major Sales (Spring/Summer/Autumn/Winter), Steam Next Fest (3 edições/ano), themed fests (Strategy, VR, Visual Novel, RPG, Cyberpunk, Deckbuilders, etc.) e eventos culturais (Lunar New Year)
- **3 seções calculadas em `now()`**: 🟢 Em andamento · ⏳ Próximos · ✅ Recentes (últimos 30 dias)
- **30 eventos pré-populados para 2026** baseados na guide-fonte Steamworks [#3551619192](https://steamcommunity.com/sharedfiles/filedetails/?id=3551619192), embarcados em `feature/events/src/main/assets/sale_calendar.json`
- **Novo módulo `:feature:events`** — domain models (`SaleEvent`, `SaleEventType`, `SaleEventStatus`) em `core:domain`; data layer com `EventCalendarLoader` + DTOs kotlinx-serialization + mapper; UI com `EventsScreen` + `EventsViewModel` + componente `EventCard` (sales principais destacadas com borda em cor primária)

> ⚠️ Sem rede ainda. PR2 adiciona cache Room + fetch do JSON remoto com TTL 24h e fallback offline. PR3 adiciona countdown badges, pull-to-refresh, deep link do banner do frontpage e mais polimento visual.

### Alterado
- ROADMAP marca **C.12 (PR1)** como concluído com link pra PR

---

## [v1.9.1] — 2026-04-28

### Alterado
- **Card HowLongToBeat na tela de detalhe**: título do card mudou de "Tempo de jogo" para **"Tempo de jogo para finalizar"** — fica explícito que a métrica é tempo até completar (não tempo já jogado pela comunidade nem tempo médio de sessão)
- **Toggle em Configurações** seguiu o mesmo padrão: agora "Tempo de jogo para finalizar (HowLongToBeat) — beta"

---

## [v1.9.0] — 2026-04-27

### Adicionado
- **Tempo de jogo via HowLongToBeat** (item B.3 do ROADMAP — PR3 de 3, fecha a feature):
    - Toggle em **Configurações** → "Tempo de jogo (HowLongToBeat) — beta", **default desligado**. Quando ligado, a tela de detalhe do jogo passa a buscar tempos médios de gameplay (Main / Main+Sides / 100%) via API não-oficial do HLTB.
    - **Card novo na tela de detalhe** (`HowLongToBeatSection`), renderizado apenas quando há dados — sem skeleton, sem mensagens de erro: se a busca falhar ou o jogo não tiver dados, o card simplesmente não aparece.
    - **Atribuição visível**: linha pequena "via HLTB: {nome do jogo retornado} · {ano}" para o usuário verificar visualmente que a busca acertou o jogo certo (Hades vs Hades II).
    - **Cache local** de 30 dias (Room) reduz drasticamente as chamadas e mantém o card instantâneo após primeira visita; em falhas de rede, dados de cache stale ainda são exibidos em vez de esconder o card.
- **Flag `hltb_enabled`** persistida em `UserPreferencesDataStore`.

### Alterado
- ROADMAP marca **B.3 como ✅** com link pra PR

> Por que beta: HLTB não tem API oficial. O endpoint usado (`/api/find` + token de sessão via `/api/find/init`) foi descoberto inspecionando o site e validado em POC (9/9 títulos resolveram corretamente, incluindo Hades vs Hades II). Pode ficar indisponível sem aviso — quando isso acontecer, basta desativar o toggle.

---

## [v1.8.4] — 2026-04-27

### Adicionado
- **Camada domain + data para HowLongToBeat** (item B.3 do ROADMAP, PR2 de 3): `HltbRepository` interface em `core:domain` + model `HltbTimes` (horas como `Double?` para distinguir "sem dados" de "0h"); `HltbRepositoryImpl` em `core:data` combinando cache Room (TTL 30 dias) + sessão em memória + auto-refresh em 403 + matching defensivo via Levenshtein (threshold 0.8) + fallback para cache stale em falhas de rede; `HltbCacheEntity` + `HltbCacheDao`; `HltbMapper.toDomain()` em `core:network`; bind Hilt em `RepositoryModule`
- **Migration Room 6→7**: cria tabela `hltb_cache` (key normalizada query lowercase/trim → matched name + 3 tempos + confidence + fetchedAt)
- **Testes do repository** (`core:data/src/test/`): mockK + coroutines-test cobrindo cache hit fresco, cache miss + write, resultado vazio, low similarity, match sem playtime, 403 retry, fallback para cache stale, desambiguação Hades vs Hades II

> ⚠️ Sem efeito visível ao usuário ainda. PR3 adiciona o badge na tela de detalhe atrás de uma flag opt-in em Settings e marca a B.3 como concluída no ROADMAP.

---

## [v1.8.3] — 2026-04-27

### Adicionado
- **Camada de rede para HowLongToBeat** (item B.3 do ROADMAP, PR1 de 3): `HltbApiService` Retrofit com endpoints `init` e `search`, DTOs `kotlinx.serialization` (`HltbInitDto`, `HltbSearchResponseDto`, `HltbGameDto`), `HltbBrowserHeadersInterceptor` (User-Agent + Referer obrigatórios — sem isso o servidor responde 403), builder de body `buildHltbSearchBody` que injeta o par dinâmico `hpKey: hpVal` exigido pelo endpoint, provides Hilt no `NetworkModule` para cliente nomeado `@Named("hltb")`
- **Setup de testes em `core:network`** (não existia): `testImplementation(libs.junit)` + `src/test/`; testes de parsing com fixtures reais capturadas da API (`init.json`, `search_hades.json`, `search_empty.json` em `src/test/resources/hltb/`); testes do builder do body validando o campo dinâmico `hpKey`
- **`.gitignore`**: novo padrão `.scratch/` para isolar POCs e scripts de captura de fixtures

> ⚠️ Sem efeito visível ao usuário ainda. PR2 adiciona repository + cache Room; PR3 adiciona o badge na tela de detalhe atrás de uma flag opt-in.

---

## [v1.8.2] — 2026-04-27

### Adicionado
- **ktlint + detekt ativos no build e no CI** (item D.16 do ROADMAP): plugins aplicados em todos os 16 módulos via `subprojects { }` no `build.gradle.kts` raiz; ktlint 1.4.1 (compatível com Kotlin 2.0.21); detekt 1.23.7
- **Config detekt em `config/detekt/detekt.yml`**: herda defaults, ajusta thresholds (LongMethod=80, LongParameterList=8 ignorando `@Composable`, MaxLineLength=140) e desliga regras barulhentas (`MagicNumber`, `TooManyFunctions`, `WildcardImport` mais permissiva)
- **`.editorconfig`** na raiz com convenções de estilo + regras opinativas do ktlint desativadas (multiline-expression-wrapping, discouraged-comment-location, property-naming, max-line-length) — ver D.17 para reativar incrementalmente
- **Baselines do detekt por módulo** (`<module>/detekt-baseline.xml`) para issues legados; CI falha apenas em código novo
- **CI (`.github/workflows/ci.yml`)**: novos steps `ktlintCheck` e `detekt` antes de `assembleDebug`
- **Item D.17 no ROADMAP:** reativar as 4 regras opinativas do ktlint uma a uma

### Alterado
- ROADMAP marca D.16 como ✅; Quick Wins atualizados

---

## [v1.8.1] — 2026-04-27

### Adicionado
- **Workflow oficial em `docs/WORKFLOW.md`:** ciclo end-to-end de 10 estágios — Discovery (ROADMAP) → Alinhamento → Plano técnico → Branch+Issue → Implementação → Validação local → Documentação → Versionamento (SemVer) → PR+CI → Merge+Tag+Release. Inclui tabelas de bump SemVer, mapeamento branch/commit/escopo e exemplo concreto aplicado ao item A.1
- **CI GitHub Actions** (`.github/workflows/ci.yml`): roda `testDebugUnitTest` + `assembleDebug` em cada PR e push para `master`. Faz cache do Gradle, sobe reports em caso de falha, e arquiva APK debug do master por 30 dias. Concretiza o item D.1 do ROADMAP
- **Templates de PR e issue** em `.github/`: pull request template com checklist alinhado ao WORKFLOW; issue templates de feature request (com campo de ID do ROADMAP) e bug report
- **Item D.16 no ROADMAP:** ativar plugins ktlint e detekt (que estão declarados em `libs.versions.toml` mas nunca aplicados em módulo)

### Alterado
- `CONTRIBUTING.md` referencia `WORKFLOW.md` como fonte de verdade do ciclo de execução
- `ROADMAP.md` agora tem nota de processo no topo, lista de Quick Wins atualizada e marca D.1 como ✅
- `docs/README.md` ganhou link para `WORKFLOW.md` na seção "Para Contribuidores"

---

## [v1.8.0] — 2026-04-24

### Adicionado
- **Banner de evento Steam na Home:** banner do evento principal da Steam Store obtido via scraping HTML de `store.steampowered.com` (regex `clusters/frontpage/page_bg_mobile`); ocultado automaticamente se a imagem falhar ao carregar

---

## [v1.7.3] — 2026-04-18

### Corrigido
- **Preços de DLCs em moeda correta (BRL):** `getOverview` substituído por `getPrices(country=BR)` para DLCs e pacotes, garantindo valores em BRL; filtro adicional de DRM Steam exclui resultados da Epic e entradas sem loja definida
- **Preços keyshop de DLCs:** comparação keyshop vs retail agora usa os dois valores da GG.deals (mesma moeda), em vez de cruzar preço keyshop GG.deals com preço ITAD
- **GgDealsMapper:** entradas com `currency != "BRL"` são ignoradas mesmo quando `region=br` — a GG.deals retorna USD para DLCs não listadas no mercado keyshop brasileiro
- **Alertas de preço por preço máximo:** removido `deals = true` da chamada `getPrices` no `PriceAlertWorker` — esse filtro retornava apenas jogos em desconto ativo, ocultando o preço corrente real e impedindo alertas por preço máximo de disparar corretamente
- **Bundle:** preço mínimo calculado apenas sobre tiers que contêm o jogo (evitava mostrar preço de outro tier irrelevante)

---

## [v1.7.1] — 2026-04-18

### Adicionado
- **Toggle global de preços keyshop:** nova seção "Preços" na tela de Configurações com switch para habilitar/desabilitar preços de keyshops (GG.deals) em todo o app
- **Opt-out de keyshop por jogo:** switch "Usar keyshop como melhor oferta" na `KeyshopPriceSection` da tela de detalhe; persistido em DataStore (`ignored_keyshop_game_ids`) e refletido nos cards de lista/deals
- **Ordenação persistida em Minha Lista:** campo de ordenação (`DISCOUNT`, `PRICE`, `TITLE`, `SAVED_AT`) e direção (`ASCENDING`/`DESCENDING`) salvos em DataStore; restaurados ao reabrir o app
- **Preços keyshop em DLCs:** `GameRepositoryImpl` busca preços GG.deals para DLCs via Steam App IDs; usa preço keyshop se for menor que o retail (apenas entradas BRL)
- **Novas DataStore keys:** `keyshop_enabled`, `ignored_keyshop_game_ids`, `my_list_sort_field`, `my_list_sort_direction`
- **Nova coluna no banco (v5 → v6):** `ignoreKeyshopFromBestPrice` em `saved_games`

---

## [v1.7.0] — 2026-04-18

### Adicionado
- **Integração com GG.deals (keyshops):** preços de keyshops exibidos na tela de detalhe do jogo via `GgDealsApiService`; preço keyshop usado como melhor oferta nos cards de Deals e Minha Lista quando for inferior ao retail
- **Seção de preço keyshop na tela de detalhe:** exibe preço atual keyshop, mínimo histórico e link para GG.deals
- **DLCs e Edições/Pacotes Steam na tela de detalhe:** lista de DLCs com preço, desconto e tags HOT/ATL; edições/pacotes com imagem do CDN ITAD
- **Imagens de DLCs e pacotes via CDN do ITAD** (`assets.isthereanydeal.com/{uuid}/banner300.jpg`)
- **Tags HOT/ATL nos cards de DLC e pacote**
- **Créditos do IsThereAnyDeal na interface**
- **Nova API externa (GG.deals):** `GgDealsApiService` (`GET v1/prices/by-steam-app-id/`); autenticação via `GgDealsApiKeyInterceptor`; chave `gg_deals_key` gerenciada em `ApiKeyDataStore` (opcional)
- **Nova coluna no banco (v4 → v5):** `keyshopPrice` e `keyshopCurrency` em `saved_games`

### Corrigido
- Tags HOT/ATL em DLCs e pacotes agora usam a mesma lógica das telas Home/Deals/Lista (baseadas em `flag` da API)
- Pacotes Steam agora referenciam o UUID correto do ITAD (via `POST lookup/id/shop/61/v1` com `"sub/{id}"`)
- `getOverview` desserializa resposta como objeto wrapper `{"prices":[...]}` e não como lista direta

---

## [v1.0.0] — 2026-04-17

> Versão inicial com todas as funcionalidades core implementadas.

### Adicionado
- **Tela Home:** trending deals, jogos populares, seções de descoberta
- **Tela Search:** busca por título com histórico persistido (Room)
- **Tela Deals:** feed paginado de ofertas com filtros (lojas, desconto mínimo, país)
- **Tela de Detalhe do Jogo:**
  - Preços por loja com desconto, flags HOT/ATL, vouchers
  - All-time low com comparação visual
  - Gráfico de histórico de preços (Vico)
  - Bundles ativos (Humble, Fanatical, etc.)
  - Serviços de assinatura (Game Pass, EA Play, etc.)
  - Screenshots em carrossel horizontal
  - Trailers via IGDB/YouTube (ExoPlayer)
  - Score de crítica (OpenCritic) com tier visual
  - Botão de salvar na lista pessoal
  - Navegação para DLCs e edições (telas individuais)
- **Minha Lista:** jogos salvos com snapshot de preço offline, notas pessoais, tags
- **Wishlist:** lista de desejos com alertas de preço configuráveis
- **Jogos Gratuitos:** agregação de Epic Free Games + FreeToGame + GamerPower
- **Coleção:** coleção pessoal do usuário
- **Lojas:** listagem das lojas disponíveis via ITAD
- **Configurações:**
  - Gerenciamento de API keys (ITAD obrigatória, RAWG/IGDB/Steam opcionais)
  - Configuração de alertas de preço (push, email, WhatsApp)
  - Intervalo e horário de verificação de preços
  - Preferências de moeda e país
- **Alertas de preço em background:**
  - AlarmManager com `setExactAndAllowWhileIdle` para alarmes precisos
  - PriceAlertWorker (WorkManager) verificando batch de até 200 jogos
  - Suporte a push, email (SMTP via JavaMail) e WhatsApp
  - Janela de dedup de 22h para evitar spam
  - BootReceiver para reagendar alarmes após reinicialização
- **Sistema de criptografia:** API keys armazenadas com AES-256-GCM (EncryptedSharedPreferences)
- **Paginação:** Paging 3 com `DealsPagingSource`, `PopularDealsPagingSource`, `GameSearchPagingSource`
- **Modo offline:** dados cacheados em Room, visíveis sem internet
- **Tags de deals:** HOT (flag "N" = novo mínimo histórico) e ATL (flag "H" = mínimo histórico)
- **Ordenação da lista:** por desconto, preço, título ou data de salvamento
- **Modos de visualização:** lista (linhas) ou blocos (grid) na aba Lista
- **Estado persistido:** modo de visualização salvo em DataStore

### Alterado
- Lojas sem relevância removidas do feed de deals
- Barra de progresso de desconto ajustada visualmente

### Corrigido
- Erros de loading de preços na lista de jogos
- Problema de navegação na BottomBar ao retornar de telas profundas
- Memory leaks identificados pelo LeakCanary
- Notificações de background causando reinicializações desnecessárias
- Horário e periodicidade de notificações respeitando timezone do dispositivo
