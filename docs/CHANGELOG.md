# Changelog — GameHunter

> Todas as mudanças relevantes neste sistema são documentadas aqui.  
> O formato segue [Keep a Changelog](https://keepachangelog.com/pt-BR/1.0.0/) e o versionamento segue [Semantic Versioning](https://semver.org/lang/pt-BR/).

---

## Tipos de mudança

- **Adicionado** — Novas funcionalidades
- **Alterado** — Mudanças em funcionalidades existentes
- **Corrigido** — Correções de bugs

---

## [v1.9.0] — 2026-04-27

### Adicionado
- **Aba Stores funcional** (item A.1 do ROADMAP, Trilha A): substitui o placeholder `Text("Stores")` por uma lista navegável de lojas digitais consumida via `service/shops/v1` do ITAD. Cada card mostra bandeira colorida (campo `Store.color` do ITAD) com a inicial do nome, o nome da loja e a contagem de ofertas ativas. Toque no ícone de ordenação alterna entre **popularidade** (default, por `dealsCount`) e **alfabética**. Pull-to-refresh recarrega.
- **Stores como 6ª aba na bottom navigation** (ícone `Storefront`, label "Lojas"): a tela passou de órfã (rota declarada mas sem entrada na UI) para destino direto da bottom nav
- **Navegação Stores → Deals com filtro por loja:** tocar numa loja navega para `dealHunter://deals?storeId={id}` e a `DealsScreen` aplica `DealsFilter(storeIds = listOf(id))` no carregamento inicial via `SavedStateHandle`. O TopBar passa a exibir `Deals — {nome da loja}` e um chip "Filtrado: {loja}" aparece logo abaixo, permitindo limpar o filtro com um toque (volta para a lista global)
- **`Screen.Deals.createRoute(storeId: String?)`** e `Screen.Deals.ROUTE_WITH_ARGS` para suportar query opcional `storeId` na rota

### Alterado
- Deep link da rota `deals` migrou de `dealHunter://deals?store={storeId}&minDiscount={value}` para `dealHunter://deals?storeId={storeId}&minDiscount={value}` (parâmetro renomeado para casar com o `navArgument`)
- ROADMAP marca A.1 como ✅; Quick Wins atualizados

### Corrigido
- **`BottomNavBar` matching de tab tolerante a query strings:** a comparação `it.destination.route == item.screen.route` falhava quando a destination registrada incluía argumentos de query opcionais (ex: rota `deals?storeId={storeId}` não casava com a tab `deals`). O efeito visual era a tab Deals não ficar selecionada e o clique cair em Home (via `popUpTo` + `restoreState`). Novo helper `String?.matchesTab(tabRoute)` aceita `route == tab` ou `route.startsWith("$tab?")`. `popBackStack` agora usa o `route` literal da destination correspondente
- **Preço respeita a loja filtrada:** `DealsPagingSource` e `PopularDealsPagingSource` chamavam `enrichWithKeyshop` incondicionalmente, fazendo GG.deals (keyshops) sobrescrever o preço da loja filtrada quando menor. Agora `enrichWithKeyshop` só roda se `filter.storeIds` está vazio ou contém `"keyshop"` — filtrar por Steam mostra preço Steam, não keyshop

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
