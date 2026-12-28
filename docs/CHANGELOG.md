# Changelog — GameHunter

> Todas as mudanças relevantes neste sistema são documentadas aqui.  
> O formato segue [Keep a Changelog](https://keepachangelog.com/pt-BR/1.0.0/) e o versionamento segue [Semantic Versioning](https://semver.org/lang/pt-BR/).

---

## Tipos de mudança

- **Adicionado** — Novas funcionalidades
- **Alterado** — Mudanças em funcionalidades existentes
- **Corrigido** — Correções de bugs

---

## [v1.25.23] — 2026-12-27

### Alterado
- **Minha Lista:** o sino do card só aparece quando o preço do jogo atende ao alerta; o sino vazio da v1.25.21 saiu. O alerta continua configurável por toque longo no card.
- **Detalhe do jogo:** os vídeos de "Sobre o jogo" voltam a tocar sozinhos (mudos, em loop), sem botão de play. A pausa em segundo plano continua.

---

## [v1.25.22] — 2026-12-23

Oitava e última onda da revisão geral (`docs/revisao/2026-12-17-geral`): limpeza, testes, observabilidade e documentação.

### Alterado
- **Banco v23:** migração 22→23 descarta as tabelas `deals`, `wishlist`, `search_history` e `price_history`, que não tinham leitura nem escrita. Minha Lista e alertas ficam intactos (`QLD-005`).
- **Diagnóstico:** Configurações → Diagnóstico agora inclui os últimos avisos e erros (com chaves de API redigidas), a tela atual e o horário com fuso no log de crash; ANR e crash nativo de execuções anteriores entram no log (`OBS-001`, `OBS-003`).
- **Cancelamento:** `runCatching`/`catch (Exception)` em código que suspende deixam de engolir o cancelamento; telas não mostram mais "Job was cancelled" como erro (`CNF-003`).
- A Home sem chave da ITAD mostra o convite para configurar em vez de um erro de chave recusada.
- Um só limite de 24 h para "preço desatualizado" e constantes nomeadas no lugar de números soltos (`LNG-002`).

### Removido
- Telas placeholder Wishlist, Coleção e Lojas; 5 componentes da Home e 5 métodos de repositório sem uso; configuração de e-mail/WhatsApp (as chaves antigas, inclusive a senha SMTP em texto puro, são apagadas no primeiro start).
- Dependências sem uso: JavaMail, activation, coil-gif, lottie e o plugin Hilt/KSP de `core:ui`; entradas do catálogo (firebase, vico, leakcanary, google-services, Jupiter, Turbine).

### Interno
- Regras do detekt reativadas (`TooGenericExceptionCaught`, `SwallowedException`, `UnusedPrivateMember` sem ignorar `@Composable`); Dependabot semanal; testes de `HomeViewModel` e `MyListViewModel`; `TESTES.md` reescrito; 7 ADRs em `docs/adr`; `CLAUDE.md` passa a ser versionado.

---

## [v1.25.21] — 2026-12-23

Sétima onda da revisão geral (`docs/revisao/2026-12-17-geral`): acessibilidade, UX e dados do usuário.

### Adicionado
- **Backup dos dados:** Configurações → "Backup dos seus dados" exporta e importa Minha Lista, notas, tags e alertas de preço num arquivo JSON versionado, pelo seletor de arquivos do sistema (`OPS-001`). Importar só adiciona; arquivo inválido não altera nada. Chaves de API e preços não entram no arquivo.
- **Minha Lista:** botão de alerta de preço visível em cada card (antes só havia o toque longo) (`FRT-002`).

### Alterado
- **Acessibilidade (TalkBack):** rótulos de ação e papéis nos elementos clicáveis do detalhe e do card da Minha Lista; títulos de seção viram cabeçalhos navegáveis (`FRT-002`). O carrossel da Home não avança sozinho com leitor de tela nem durante o arraste (`FRT-006`). Botões de ícone com 48 dp de área de toque (`FRT-007`).
- **Contraste:** textos secundários passam a cumprir WCAG AA (`FRT-005`); novo `ContrastTest` valida os tokens. O app é só escuro: o tema claro foi removido e as cores dinâmicas trocam apenas o destaque.
- **Deep links:** `dealhunter://` em minúsculas também funciona (além de `dealHunter://`); `home` e `events` ganham intent-filter (`FRT-009`).
- **Troca de aparelho:** o banco (Minha Lista, alertas) agora é incluído na transferência direta entre aparelhos (`OPS-001`).
- A versão exibida em Configurações é lida do APK em runtime (`QLD-006`).

---

## [v1.25.20] — 2026-12-23

Sexta onda da revisão geral (`docs/revisao/2026-12-17-geral`): desempenho, mídia e rede.

### Adicionado
- **IGDB/Twitch:** campo **Client Secret** em Configurações; com ele o app gera o token sozinho e o renova quando expira (~60 dias). O token passa a ser opcional (`CNC-002`)

### Alterado
- **Vídeos da descrição** viram poster com botão de play: só tocam após o toque, um por vez, e pausam em segundo plano. O trailer do visualizador pede foco de áudio e pausa ao desconectar o fone (`PRF-001`, `FRT-003`)
- **Minha Lista:** o refresh busca menor preço histórico, preços e keyshop em lote e grava tudo em transações únicas (`PRF-002`)
- Detalhe do jogo: `appdetails` da Steam fica 5 min em memória e uma só consulta ao Room por lote (`PRF-003`, `PRF-004`)
- Filtro por loja em Ofertas: uma etapa de rede a menos por página (`PRF-006`)
- Imagens de cards, carrossel e conquistas com `AsyncImage` (`PRF-005`)
- Um cliente HTTP base compartilhado entre as APIs e o carregador de imagens (`RED-002`)

### Corrigido
- Erro 429: espera limitada a 8 s (antes podia segurar a tela por até ~30 s) (`RED-001`)
- HowLongToBeat: descoberta do endpoint com limites de tamanho e de tempo; falha não vira definitiva; 404 também renova (`RED-003`, `CNC-001`)
- Requisições simultâneas com token IGDB vencido deixam de falhar com 401 (`CNC-002`)

## [v1.25.19] — 2026-12-23

Quinta onda da revisão geral (`docs/revisao/2026-12-17-geral`): regras de preço num lugar só. Onda **parcial**: refatorações estruturais (5.9 a 5.11) ficam para uma rodada própria.

### Corrigido
- **O mesmo preço mostrava descontos diferentes em telas diferentes** (49% num card, 50% no detalhe; o alerta de 50% não disparava): uma só regra, truncada sobre centavos como a ITAD (`COR-011`)
- **Oferta sem preço informado podia aparecer como "GRÁTIS" e como melhor oferta:** grátis agora exige preço 0 e desconto de 100% (`DAD-003`, parcial)
- **O detalhe do jogo ignorava a flag de menor preço histórico da ITAD** em `getGamePrices`: agora usa o mesmo mapeador das demais telas (`QLD-009`)

### Alterado
- Regras de melhor oferta, selos HOT/ATL, keyshop e flags da ITAD movidas para `core:domain/pricing`, com testes; cópias nas telas e nos feeds substituídas (`QLD-001`, `QLD-002`, `QLD-008`, parcial)

## [v1.25.18] — 2026-12-23

Quarta onda da revisão geral (`docs/revisao/2026-12-17-geral`): chaves de API, segurança e privacidade. **Atenção:** o build debug passa a ser outro app (`com.dealhunter.app.debug`), com dados próprios.

### Corrigido
- **Testar uma chave de API podia apagá-la:** o teste não grava mais nada, e distingue "chave inválida" de "sem conexão" (`SEG-003`)
- **Qualquer falha ao abrir o armazenamento seguro apagava todas as chaves e as guardava em texto puro:** só corrupção real apaga; sem texto puro; aviso na tela; chaves antigas em texto puro são migradas (`SEG-004`)
- **Links vindos das APIs abriam qualquer esquema:** só `http` e `https` (`SEG-005`)
- **Notificações e atalhos aceitavam outro app como destino:** restritos ao próprio pacote (`SEG-006`)
- **O compartilhamento de arquivos expunha toda a pasta interna do app, e o limite do log de falhas cortava o crash mais recente:** só `files/diagnostics/`, gravação atômica, e o mais recente sempre sobrevive (`SEG-007`, `CNF-005`)
- **Build debug assinado com a chave de release:** agora usa a chave debug e o sufixo `.debug` (`SEG-001`)

### Adicionado
- **Configurações → "Permitir conteúdo adulto"** (ligado por padrão): controla o cookie de maioridade enviado à Steam (`PRV-002`)

### Alterado
- Campos de chave sem sugestões do teclado e tela de Configurações protegida contra captura de tela (`SEG-008`)
- CI com permissões mínimas, ações fixadas por SHA e varredura de segredos (`DVO-003`)
- `PRIVACIDADE.md` e `SEGURANCA.md` reescritos a partir do código (`PRV-001`)

## [v1.25.17] — 2026-12-23

Terceira onda da revisão geral (`docs/revisao/2026-12-17-geral`): alertas de preço e notificações. **O banco passa para a versão 22** (nova coluna em `saved_games`; os dados são preservados).

### Corrigido
- **Alerta com tempo de espera longo ou preço keyshop antigo podia notificar um preço que não existe mais:** o keyshop é consultado de novo antes de comparar e só vale com até 24h (`COR-005`)
- **A verificação ignorava lotes de preços que falhavam e dava o ciclo por concluído:** agora refaz (até 5 tentativas) e termina como falha com motivo (`ASY-002`)
- **O aviso podia ser perdido ou duplicado:** o registro de envio é gravado antes de notificar e desfeito se a notificação falhar; com notificações bloqueadas nada é registrado (`ASY-003`)
- **Um atraso de horas na execução suprimia a notificação do dia seguinte (janela fixa de 22h):** o controle agora é por ciclo agendado, e uma queda de preço depois do aviso notifica de novo (`COR-007`)
- **Snapshot da Minha Lista guardava só as lojas do filtro:** passa a guardar o preço de todas as lojas (`COR-004`)
- **"Limpar cache" e a troca de horário apagavam o registro de avisos enviados** e remover um jogo deixava o alerta dele para trás (`DAD-005`)
- **A poda de 7 dias do cache apagava os dados de jogos da Minha Lista**, que alimentam o detalhe offline (`DAD-004`)
- **Cancelamento de corrotinas era engolido pela verificação** (`CNF-003`)

### Adicionado
- **Status da última verificação** em Configurações → Notificações (hora, resultado, jogos verificados, alertas encontrados, aviso se estiver atrasada) e **recuperação de ciclo perdido** na abertura, no boot e na atualização (`OBS-002`, `ASY-004`)

### Alterado
- **Removido o serviço "Manter app ativo em background"** (e o botão em Configurações): o Android 12+ o bloqueava em segundo plano; a verificação continua pelo alarme + WorkManager, com foreground opcional (`ASY-001`, `SOP-001`)
- Lógica da verificação extraída para `PriceAlertRunner`, testável na JVM (`ARQ-002`, `TST-002`); relógio injetável (`TST-006`)

## [v1.25.16] — 2026-12-23

Segunda onda da revisão geral (`docs/revisao/2026-12-17-geral`): ofertas, filtros e alertas de preço.

### Corrigido
- **Botão "Configurar agora" da aba Deals não fazia nada:** agora abre Configurações (`FRT-001`)
- **Mensagens de erro apareciam em inglês e técnicas** ("Unable to resolve host", "HTTP 401"): Home, Deals, Detalhe, Minha Lista e Jogos Grátis mostram texto em português para sem conexão, tempo esgotado, chave recusada, limite de requisições e falha do serviço (`FRT-004`)
- **Detalhe de um jogo nunca aberto, sem rede, ficava vazio:** agora mostra o erro com "Tentar novamente" (`CNF-001`)
- **Preço de keyshop em dólar aparecia como se fosse em reais**, trocando a loja oficial por um "Keyshop" falso nos feeds Deals e Em alta (`COR-001`)
- **Filtro por loja comparava preços de moedas diferentes** e escondia jogos em que a loja escolhida era a mais barata (`COR-009`)
- **Feed "Em alta" parava no primeiro lote sem resultado** com filtro de loja ou desconto alto; a Home "Populares" também descartava para sempre os jogos além dos 10 primeiros de cada lote (`COR-008`)
- **Filtro de lojas confundia DRMs com nomes parecidos** (Beamdog, Headup, Battlestate, "Original…") com EA ou Battle.net; o casamento agora é por palavra inteira (`COR-010`)
- **Datas de ofertas com deslocamento de fuso (`+02:00`) viravam "sem data" em Android 8 a 13:** uma única função de leitura de data substitui quatro cópias (`COR-006`)
- **Jogo repetido na virada de página podia derrubar a lista de ofertas** (chave duplicada) (`DAD-002`)
- **Alerta de percentual salvo com 0% notificava qualquer jogo:** limite abaixo de 1% nunca dispara, e o slider agora vai de 5% a 100% com padrão de 50% (`COR-002`)
- **Preço máximo do alerta não aceitava vírgula** (`49,90` virava `4990`) e salvava sem avisar quando inválido: o campo aceita vírgula, ponto e milhar e mostra erro (`COR-003`)
- **Alerta de preço máximo não disparava para jogo que ficou grátis** (R$ 0 com 100% de desconto) (`COR-012`)

### Alterado
- A primeira carga da seção "Populares" da Home pode trazer mais de 10 jogos (o lote inteiro, sem corte)
- Testes de caracterização para os feeds de Deals e Em alta com serviços falsos (`TST-004`)

## [v1.25.15] — 2026-12-23

Primeira onda da revisão geral (`docs/revisao/2026-12-17-geral`): rede de segurança e travamentos na abertura do app.

### Corrigido
- **App travava ao abrir em instalações com banco antigo (v1 ou v2):** a migração 2→3 não acrescentava as 6 colunas que `alert_log` ganhou no commit `54e2a2d`, então o Room recusava o banco migrado a cada abertura e a única saída era apagar os dados. A migração agora cria as colunas e preserva as linhas (`DAD-001`)
- **App travava com arquivo de preferências corrompido ou valor de visualização desconhecido:** os 3 DataStores passam a restaurar os padrões em vez de lançar exceção a cada leitura, o fluxo de cores dinâmicas ganhou `catch` e `ViewMode.valueOf` virou `ViewMode.fromName` (cai em grade) (`CNF-002`)
- **Chave colada com espaço, quebra de linha ou caractere invisível derrubava o app em toda chamada IGDB:** as credenciais são normalizadas ao salvar e validar, o `IgdbAuthInterceptor` converte valor inválido em `IOException` e o card de configurações mostra "inválida" em vez de gravar (`SEG-002`)
- **Exceção inesperada ao carregar o detalhe do jogo derrubava o app:** o resultado do `async` de `getGame` agora é capturado e devolvido ao `catch`, que mostra o estado de erro (`CNF-004`)
- **22 testes unitários dos repositórios ProtonDB, Steam e Twitch estavam quebrados desde `d02e18d`:** `android.util.LruCache` foi trocado por um LRU em Kotlin puro e sincronizado (`TST-001`)

### Alterado
- **CI roda em todas as branches e em todo pull request** (antes só em `master`) (`DVO-001`)
- **Cadeia de migrações do Room coberta por teste na JVM:** executa as migrações 9→21 num SQLite em memória e compara com o schema exportado. Dependência nova, só de teste: `sqlite-jdbc` (`TST-003`)

## [v1.25.14] — 2026-06-21

### Corrigido
- **Edições/Pacotes e DLCs com foto errada e que não abriam (ex.: "Street Fighter™ 6 Years 1-2 Fighters Edition" na aba do SF6):** o card de uma edição mostrava a capa do jogo base e, ao tocar, voltava pro próprio jogo base em vez de abrir a edição. Causa: tanto `getSteamPackages` quanto `getDlcs` resolviam o ITAD UUID de **todos** os itens com **uma única** chamada batch (`lookup/id/shop/61` para `sub/{id}`/`app/{id}`), embrulhada em `getOrDefault(emptyMap())`. Isso criava dois modos de falha: **(A)** um Sub/App ID que o ITAD não indexa (caso de várias edições) ficava sem `itadGameId` permanentemente; **(B)** se a chamada batch falhasse (timeout/rate-limit), **todos** os itens da seção perdiam o UUID de uma vez. Sem `itadGameId`, `onPackageClick` caía no fallback `?: gameId` (voltava ao jogo base) e a imagem caía no `header.jpg` do app base (a "foto errada"). Fix: novo `resolveShopIdsToItadUuids` faz o batch e, para cada item ainda sem UUID, **fallback por título exato** (`games/lookup/v1?title=`, mesmo recurso que acha jogos deslistados como Jump Force) — um por item, com `Semaphore(3)` e teto `MAX_TITLE_FALLBACKS=25` (logado quando excede) para não disparar uma tempestade de chamadas quando o batch falha num jogo com muitas DLCs. Assim um item resolve sempre que o ITAD tiver o jogo por título, independente de indexação por Sub/App ID, e uma falha transitória do batch deixa de zerar a seção inteira. Aplicado às duas superfícies (Edições e Pacotes + DLCs)

## [v1.25.13] — 2026-06-21

### Corrigido
- **"Mínimo histórico" podia ficar ACIMA da "Melhor oferta" (keyshop que historiza em USD mas vende em BRL):** no Street Fighter V: Champion Edition + Season 5 Premium Pass Bundle, a melhor oferta era a PlanetPlay a **R$ 51,46** (deal vigente já convertido para BRL pelo ITAD), mas o card "Mínimo histórico (Todos os tempos)" exibia **R$ 66,08** (Steam) — um mínimo histórico *maior* que o preço de hoje. Causa: a PlanetPlay registra todo o seu histórico no `/games/history/v2` em **USD** (US$ 8,80, 9,99…), que o filtro de moeda BRL descarta corretamente (evita ATL fantasma de tratar US$ como R$); como o histórico-BRL passa a "enxergar" só até a Steam, o ATL recalculado client-side ficava acima da oferta atual. Fix: `enrichWindowsWithOccurrence` (`GameDetailViewModel`) agora recebe os preços atuais já filtrados (BRL + lojas permitidas + inferência por publisher) e injeta a **melhor oferta atual como piso** das 3 janelas (3m/1y/all-time) via `lowerOf` — a oferta vigente é uma observação válida de "hoje", dentro de todas as janelas, então o ATL nunca fica acima dela. Mantém o filtro estrito de moeda no histórico e o respeito a `disabledStores` (decisão da v1.25.7). Sem histórico nas lojas permitidas, o card continua escondido (não fabrica ATL só com a oferta atual). Resultado no exemplo: ATL e janelas 1y/3m passam a **R$ 51,46 (−75%)**, consistente com a Melhor oferta

## [v1.25.12] — 2026-06-03

### Adicionado
- **Keyshop e features Steam voltam para jogos deslistados da Steam (ex.: Rocket League):** o bloco "Keyshop" (GG.deals), reviews Steam, ProtonDB, jogadores online e conquistas são todos indexados por **Steam App ID**. Em jogos deslistados da Steam (Rocket League virou F2P/exclusivo Epic em 2020), o ITAD `games/info/v2` devolve `appid = null` e a busca da Steam não lista o título — então `game.steamAppId` ficava null e o `GameDetailViewModel` pulava `loadKeyshopPrice()` e todas as demais chamadas Steam (gating em `game.steamAppId?.let { … }`). Fix: novo `DelistedSteamAppIds` (`core/data/util`) com **3860** mapeamentos `título → Steam App ID` (fonte: lista completa "delisted from Steam" da PCGamingWiki via query Cargo, campo `Steam_AppID`; dedup estrutural descarta appid usado por mais de um título — classe de erro de wiki, ex.: NBA 2K13/2K15 e Marvel UA com appid de outro jogo). Os dados ficam em `core/data/resources/delisted_steam_appids.tsv` (carregado em runtime via classloader), fora do código para não estourar o limite de bytecode por método da JVM. `GameRepositoryImpl.getGame`/`getGameCachedOnly`/`getKeyshopPricesBatch` aplicam o override quando o ITAD não traz appid e **persistem no Room**, então todos os consumidores (keyshop no detalhe e na lista, DLCs, packages, reviews, ProtonDB, players, conquistas) herdam. O override só é consultado quando o ITAD não traz appid, logo jogos ativos não são afetados (o appid do ITAD tem precedência). Coberto por `DelistedSteamAppIdsTest`. Nota: keyshop de F2P pode ser revenda de chave legada (Rocket League → R$ 3.227); o valor é exibido como a GG.deals retorna, sem filtro de sanidade
- **Busca encontra jogos deslistados da Steam (ex.: Jump Force):** o `games/search/v1` do ITAD omite jogos sem disponibilidade atual — buscar "Jump Force" retornava só matches fuzzy (Jump King, Jump Space…), nunca o jogo. A busca do app não filtrava nada; o índice do ITAD é que não os indexa. Fix: `GameSearchPagingSource` agora complementa o `searchGames` com `lookupGameByTitle` (`games/lookup/v1?title=`), que faz match **exato** de título contra o catálogo inteiro e encontra os deslistados; o resultado é mesclado no topo (deduplicado por id). Cobre quando o usuário digita o título completo — buscas parciais continuam só com o search (lookup é exato). Coberto por `GameSearchMergeTest` (3 casos). Reaproveita o `ItadGameLookupDto` já existente (usado por `lookupGameByAppId`)

## [v1.25.11] — 2026-06-03

### Corrigido
- **Crash `ForegroundServiceDidNotStopInTimeException` no Android 15+ (visto em Samsung Android 16):** o `PriceMonitorService` é um Foreground Service do tipo `dataSync`, que no Android 15+ (API 35) tem timeout cumulativo (~6h/24h). Ao atingir o limite, o sistema chama `Service.onTimeout(...)` e, se o serviço não parar em segundos, mata o app com essa exceção. O serviço não tratava `onTimeout`. Fix: override de `onTimeout(startId, fgsType)` (`@RequiresApi(35)`) que faz `stopForeground` + `stopSelf` de forma limpa. Os alertas de preço não dependem do serviço — rodam via `AlarmManager.setExactAndAllowWhileIdle` → `PriceAlertAlarmReceiver` → `PriceAlertWorker`, que acordam o app mesmo com o processo morto; o serviço é reiniciado por `MainActivity.onStart()` quando o usuário reabre o app

## [v1.25.10] — 2026-06-03

### Alterado
- **Timestamp do log de crash agora em `HH:mm - dd-MM-yyyy` (24h):** antes saía em ISO-8601 (`2026-06-03T14:23:45.123-03:00`). `CrashReporter` passou a formatar via `DateTimeFormatter.ofPattern("HH:mm - dd-MM-yyyy")` no fuso do dispositivo — ex.: `14:23 - 03-06-2026`

### Adicionado
- **Botão "Copiar" no card de Diagnóstico (Settings):** copia o log de crash **inteiro** para a área de transferência, para colar em qualquer lugar (chat, e-mail). Disponível tanto na linha de ações do card quanto dentro do diálogo "Ver" ("Copiar tudo"). Em Android < 13 mostra um Toast de confirmação; em 13+ o sistema já exibe seu próprio aviso de cópia. A linha de ações virou `FlowRow` para os 4 botões (Ver/Copiar/Compartilhar/Limpar) quebrarem linha em telas estreitas

### Corrigido
- **Log de crash truncava o stack trace com "... N more":** `CrashReporter` gravava o trace via `Throwable.stackTraceToString()`, que colapsa frames comuns das causas em "... N more" — tanto a cópia quanto o compartilhamento saíam incompletos. Novo `fullStackTraceString()` expande **todas** as frames de cada `cause`/`suppressed` (com guarda de referência circular, à la `printStackTrace` da JVM). Vale para crashes registrados a partir desta versão; logs já gravados permanecem como estavam. Coberto por `CrashReporterTest` (3 casos)

## [v1.25.9] — 2026-06-03

### Corrigido
- **Keyshop de DRM proprietário vazava no "Mínimo histórico" mesmo com a loja desativada:** com Rockstar e Epic desativados em Configurações, o card "Mínimo histórico" do Red Dead Redemption 2 ainda exibia GreenManGaming. Causa: o datapoint do `/games/history/v2` **não carrega `drm`** (ver `ItadPriceHistoryEntryDto`), então o filtro de `getPriceHistory` só consegue agir por `shop.name` (`isStoreNameAllowed`) — e "GreenManGaming" não casa com nenhuma chave de loja. Diferente das ofertas atuais, o histórico não passava pela inferência por publisher. Fix: novo `applyPublisherInferenceToHistory` em `StoreFilterUtil` (predicado `survivesPublisherInference` compartilhado com `applyPublisherInferenceToPrices`), aplicado às duas superfícies do `GameDetailViewModel` (`loadGameData` e `reloadPriceData`). Para um jogo com publisher proprietário (RDR2 → Rockstar), keyshops genéricas sem DRM declarado herdam o launcher inferido e são removidas das 3 janelas (3m/1y/all-time) e do `priceHistory` — consistente com a lista de ofertas atuais. `reloadPriceData` ganhou fallback de publisher via `getGameCachedOnly` para cobrir o toggle durante a primeira carga. Coberto por `StoreFilterUtilTest` (6 casos)

## [v1.25.8] — 2026-05-28

### Corrigido
- **PriceAlertWorker disparava alertas falsos com preço em moeda errada:** `CheckPriceAlertsUseCase` compara `price.current <= alert.threshold` aritmeticamente, mas `Price.current` podia vir em USD/EUR (ITAD retorna entries em outras moedas quando a loja não tem cobertura BRL — ex: Humble Store em alguns jogos). Resultado: alerta `MAX_PRICE=R$ 50` disparava se Humble oferecesse o jogo por US$ 19,99 (lido como se fosse R$ 19,99). Mesma classe de bug que já corrigimos no GameDetail e Home. Fix: `PriceAlertWorker.toPriceList()` agora filtra `currency.isInCurrency("BRL")` antes de chegar no use case nas duas fases (jogos com alerta + atualização de cache para jogos sem alerta)
- **PriceAlertWorker salvava ATL em moeda errada e de lojas desativadas:** Fase 3 do worker (atualização de `allTimeLow` no cache do Room) chamava `getHistoryLow` e salvava sem filtros — cache da MyList passava a exibir ATL fantasma em USD ou de loja que o usuário desabilitou em Configurações. Fix: filtros de moeda BRL e `isStoreNameAllowed(disabledStores)` aplicados antes do `savedGameDao.updateAllTimeLow`, consistente com `fetchAtlTraditional` em `GameRepositoryImpl`
- **Paging sources marcavam tags HOT/ATL falsas:** `DealsPagingSource.applyAtl` e `PopularDealsPagingSource.enrichWithVoucherAtl` comparavam `deal.salePrice` (qualquer moeda) com `low.price.amount` (BRL) sem checar — deals em USD podiam ser marcados como ATL/HOT incorretamente. Fix: guard `low.price.currency.isInCurrency(deal.currency)` antes do reconcile, mesmo padrão do `enrichDealsWithVoucherAtl` no GameRepositoryImpl
- **`getBundles` exibia preço fantasma de bundles em moeda errada:** `GameRepositoryImpl.getBundles` lia `tier.price.amount` sem validar `tier.price.currency`. Humble Bundle ocasionalmente retorna preço em USD para alguns jogos sem cobertura BRL — `lowestTierPrice` exibido como `R$ 19,99` quando era `US$ 19,99`. Fix: `.filter { it.price?.currency.isExpectedCurrency() }` antes do `mapNotNull { it.price?.amount }`, consistente com o resto do `GameRepositoryImpl`
- **`enrichDealsWithKeyshopPrice` substituía deal Steam por keyshop em moeda errada:** GG.deals pode retornar `currency = "USD"` quando o jogo não tem cobertura keyshop BR. Sem guard, um keyshop em US$ 20 vencia deal Steam BR R$ 50 silenciosamente, e o card "Melhor Oferta" mostrava o preço USD como se fosse BRL. Fix: validar `ggPrices.currency.isInCurrency("BRL")` antes de comparar com `deal.salePrice`, mesmo padrão já aplicado em `getDlcs` (linha ~834)
- **`reloadPriceData` perdia Steam priceOverview quando disparado durante a primeira carga:** ao togglar loja em Configurações antes de `loadGameData` popular `uiState.game`, `steamAppId` era null → `getAllTimeLow` caía no fallback ITAD (sem regular canônico Steam). Fix: fallback para `getGameCachedOnly(gameId)?.steamAppId` quando o uiState ainda não tem game

### Refatorado
- **`getSteamPackages` e `getDlcs` unificados ao helper `isInCurrency("BRL")`:** três comparações `== "BRL"` case-sensitive em `GameRepositoryImpl` (linhas ~700, 806, 834) trocadas pelo helper case-insensitive, padronizando com o resto do código. ITAD retorna uppercase consistentemente, risco era baixo, mas inconsistência convidava regressões futuras
- **`SavedGameDao.updateAllTimeLowBatch`:** novo método `@Transaction` que aplica N updates de ATL em uma única transação, análogo a `updatePricesBatch`. `PriceAlertWorker` fase 3 agora coleta os updates e aplica via batch — evita N emissões no Flow `getAll()` que disparariam recomposição em cascata no MyList enquanto o worker termina

---

## [v1.25.7] — 2026-05-28

### Alterado
- **Card "Mínimo histórico" totalmente refatorado:** layout reorganizado em lista compacta de 3 linhas (Últimos 3 meses → Último ano → Todos os tempos), cada linha mostrando preço, cut% e — quando há match no histórico — loja+data da última ocorrência. A fonte das 3 linhas foi unificada: todas vêm do `priceHistory` (`/games/history/v2`) processado client-side com `minByOrNull` em janelas crescentes (cutoff 90d, 365d, 0d para all-time). A ordem natural decrescente do response da ITAD garante que `minByOrNull` retorna a **última ocorrência cronológica** do menor preço — comportamento consistente entre as 3 linhas, satisfazendo a relação matemática `ATL ≤ 1y ≤ 3m` por construção. Os agregados `historyLow.y1/m3` do `/games/prices/v3` deixaram de ser usados para os preços das janelas (não retornavam loja/data e podiam incluir lojas desabilitadas pelo usuário). O `since` do `getPriceHistory` foi ampliado para `2010-01-01` cobrindo o histórico ATL completo
- **Cut% calculado contra preço cheio canônico da Steam:** o cut das 3 linhas agora usa o `price_overview.initial` do `store.steampowered.com/api/appdetails` como base, com fallback para o `regular` do primeiro deal atual em `/games/prices/v3`. `SteamPriceOverviewDto` adicionado, com `@SerialName("final")` para mapear o campo reservado do Kotlin. Garante consistência visual entre as 3 linhas e bate com o cut "atual" exibido por outros sites
- **`getAllTimeLow` simplificado:** removidas as chamadas a `/games/historylow/v1` e `/games/storelow/v2` no caminho `withWindows=true` (GameDetail) — função agora só busca o `regularPrice` (Steam + ITAD prices/v3) e retorna placeholder; o ViewModel monta o ATL completo do priceHistory. Caminho `withWindows=false` (MyListViewModel.refreshPrices) preservado via `/games/historylow/v1` em método separado `fetchAtlTraditional`, mantendo MyList funcionando sem chamadas extras

### Corrigido
- **Card de "Mínimo histórico" sumia ao desativar a loja do ATL:** quando o ATL principal era de loja desativada (ex: GOG no Cyberpunk 2077), `getAllTimeLow` retornava `null` e o card desaparecia. Refator unificado resolve por construção — `priceHistory` já é filtrado por lojas permitidas em `getPriceHistory` (via `isStoreNameAllowed`), então o card sempre mostra o melhor preço entre lojas que o usuário aceita
- **Preços fantasma em USD sendo lidos como BRL:** Humble Store retornava deals do Cyberpunk em USD no `/games/history/v2` (sem cobertura BRL para algumas lojas/jogos). O mapper lia `amount=20.99` como R$ 20,99 quando era US$ 20,99 (~R$ 105), produzindo ATL falso. **Correção sistêmica**: helper `String?.isExpectedCurrency()` filtra entries com moeda diferente de BRL em todos os pontos onde preços ITAD são comparados aritmeticamente — `getAllTimeLow` (4 fontes: primaryLow, fallbackLow, regularFromPrices, Steam priceOverview), `getGamePrices`/`getGamePricesBatch` (card de preços atuais), todos os deals listings (`getDeals`, `getLowestPriceDeals`, `getAllTimeLowDeals`, `getPopularDeals`), `enrichDealsWithVoucherAtl` (tags HOT/ATL re-marcadas), e mapper `toPriceHistoryList(expectedCurrency)`. Lojas sem cobertura BRL simplesmente ficam ausentes da seleção
- **Gráfico de histórico de preços com gráficos removido:** seção "📈 Histórico de preços" (composable `PriceHistoryChart` + uso, ~165 linhas) deletada por completo. O endpoint `/games/history/v2` continua sendo usado, agora como fonte única do card de mínimos
- **DTO de `/games/history/v2` corrigido:** o response tem estrutura `{timestamp, shop, deal: {price, regular, cut}}` com `deal` aninhado, diferente do `ItadDealItemDto` que assume nível raiz. Novo `ItadPriceHistoryEntryDto` modela corretamente, evitando preços virem como `0.00` por defaults silenciosos do parser. Combinado com `truncatedTo(SECONDS)` no `since` para evitar HTTP 400 da API por microsegundos
- **`getPriceHistory` rejeitado com HTTP 400 ao usar `since`:** API ITAD rejeitava timestamps com fracionários (`2025-05-28T06:12:43.463002Z`). Usado formato simples ISO-8601 (`2010-01-01T00:00:00Z`)
- **MyList podia salvar ATL de loja desativada:** durante o refactor do `getAllTimeLow`, a nova função `fetchAtlTraditional` (caminho `withWindows=false` usado pelo `MyListViewModel.refreshPrices`) perdeu temporariamente o filtro `isStoreNameAllowed(disabledStores)` que existia no método original. Restaurado para preservar o comportamento histórico — MyList card continua respeitando lojas desativadas em Configurações

### Refatorado
- **Helper `String?.isInCurrency(expected)`** extraído para `core/data/util/StoreFilterUtil.kt`, compartilhado entre `GameRepositoryImpl` e qualquer caller futuro que precise validar moeda de DTOs ITAD/Steam. Documenta o motivo (entries USD da ITAD quando lojas sem cobertura BRL)

### Removido
- `PriceHistoryChart` composable (~165 linhas) e imports relacionados (`Canvas`, `Offset`, `Path`, `PathEffect`, `StrokeJoin`, `Fill`, `Stroke`)
- Lógica de fallback `historylow/v1` + `storelow/v2` em `getAllTimeLow` para GameDetail (substituída por priceHistory unificado)
- Data class interna `ResolvedAtl` (não necessária após refator)
- Função `reconcileAtlWithHistory` no ViewModel (não necessária após unificação)
- Função interna `enrichWindow` por preço alvo (substituída por `minInWindow`)

---

## [v1.25.6] — 2026-05-28

### Corrigido
- **Gráfico "📈 Histórico de preços" nunca renderizava:** o DTO do response de `/games/history/v2` (ITAD) estava modelado como `List<ItadPriceHistoryResponseDto>` com wrapper `{id, history}` que **não existe na API** — o endpoint retorna um array direto de datapoints `{timestamp, shop, deal}`. Com `ignoreUnknownKeys=true` + `isLenient=true` + `coerceInputValues=true` no Json config, o parser produzia silenciosamente N wrappers vazios (`id=""`, `history=[]`), o `firstOrNull { it.id == gameId }` no repositório retornava `null`, e a seção do gráfico ficava oculta sem nenhum log/erro. Bug silencioso que existia desde a primeira versão do feature — nunca foi detectado porque não havia testes para esses DTOs. **Correção**: `ItadApiService.getPriceHistory` agora retorna `List<ItadDealItemDto>` direto; mapper `toPriceHistoryList` virou extensão de `List<ItadDealItemDto>`; `GameRepositoryImpl.getPriceHistory` remove o `firstOrNull` desnecessário; arquivo `ItadPriceHistoryDto.kt` removido por inteiro (modelo obsoleto)
- **Diagnóstico do AllTimeLowCard:** adicionado `Timber.d` em `getAllTimeLow` registrando os valores finais de `last1YearLow` e `last3MonthsLow` recebidos da ITAD — facilita debug de casos onde uma das janelas vem `null` por ausência de dados naquele país/jogo

---

## [v1.25.5] — 2026-05-28

### Adicionado
- **Card "Mínimo histórico" agora exibe 3 janelas:** abaixo do ATL all-time, foram adicionadas duas faixas secundárias com o menor preço no **último ano** e nos **últimos 3 meses**, alinhado com o que o próprio site isthereanydeal.com mostra. Valores vêm dos agregados nativos `historyLow.y1` e `historyLow.m3` retornados por `/games/prices/v3` (ITAD) — `ItadPriceDto` ganhou o campo `historyLow` e `GameRepositoryImpl.getAllTimeLow` agora chama `/games/historylow/v1` e `/games/prices/v3` em paralelo via `coroutineScope` (mantém latência total = `max(t1, t2)`). Quando uma janela não tem dados (jogos sem histórico longo), exibe "—" para preservar o layout. Edge case: se o ATL foi recente, as três janelas mostram o mesmo valor por design (mais previsível para o usuário do que ocultar duplicatas)

---

## [v1.25.4] — 2026-05-23

### Adicionado
- **Rockstar nas lojas desativáveis:** sétima entrada em Configurações → Lojas e Plataformas. Toggle off bloqueia deals cuja loja ou DRM correspondam a Rockstar Games Launcher / Social Club (GTA V, Red Dead Redemption 2, Max Payne 3, etc.), atravessando paging sources, repositórios, seletores de loja na aba Deals e o `PriceAlertWorker`
- **DRM Free como toggle separado:** oitava entrada em Lojas e Plataformas. Útil para keyshops ambíguas (Humble/GMG vendendo títulos como RDR2 rotulados como "DRM Free" quando o resgate real é em launcher proprietário). Permitido por padrão para preservar ofertas legítimas de jogos GOG-style vendidos em Humble
- **Inferência de DRM por publisher (GameDetail + PriceAlertWorker):** quando o ITAD não declara `drm` para um deal (caso comum: GTA V Enhanced/RDR2 no Humble Store sem DRM informado), o app agora usa `Game.publisher` como hint — publishers Rockstar/Ubisoft/EA/Activision-Blizzard/Microsoft/Epic/CD Projekt mapeiam para o launcher correspondente, e o filtro `isShopAllowed` é reaplicado. A inferência dispara **apenas em lojas não-canônicas** (keyshops como Humble, GMG, Fanatical, Nuuvem); deals da Steam, Epic, GOG, Ubisoft, EA, Blizzard, Microsoft ou Rockstar com `drm = ""` mantêm o DRM implícito da própria plataforma — evita o bug de a Steam ser bloqueada quando o usuário desativa Rockstar e o ITAD não declara DRM para o deal Steam. Função utilitária `applyPublisherInferenceToPrices` extraída para `StoreFilterUtil` e usada tanto no GameDetail quanto no `PriceAlertWorker` (que injeta `GameDao` para lookup dos publishers dos jogos salvos) — garantindo coerência entre o que o usuário vê na tela e os alertas que recebe
- **MyList agora reage a `disabledStores` em tempo real:** cards de jogos salvos exibiam preços de lojas desativadas até o próximo `PriceAlertWorker` rodar (cache stale em `SavedGameEntity.prices`). `MyListViewModel` passou a observar `getDisabledStores()` e a refiltrar in-memory via `isShopAllowed` + `applyPublisherInferenceToPrices` (lookup do publisher por `getGameCachedOnly` em paralelo). Aplicado também na primeira coleta de `observeData` para evitar flash de preços não filtrados na inicialização
- **`getAllTimeLow` e `getPriceHistory` filtram por `disabledStores`:** o card "Menor preço histórico" e o gráfico de histórico em GameDetail não exibem mais pontos/valores de lojas desativadas. ATL retorna `null` quando o ATL atual é de loja desativada (UI exibe placeholder); `getPriceHistory` filtra entradas via `isStoreNameAllowed`. `GameDetailViewModel.reloadPriceData` recarrega prices + ATL + histórico ao toggle

### Corrigido
- **App pegava só o PRIMEIRO DRM da lista do ITAD:** ITAD retorna `drm: List<ItadDrmDto>` (ex.: `[Steam, Rockstar Social Club]` para chaves cross-platform), mas todos os 9 call sites usavam `drm.firstOrNull()?.name` — perdendo informação dos DRMs adicionais. Causa raiz dos deals Rockstar que vazavam mesmo com Rockstar desativado: quando o ITAD retornava `[Steam, Rockstar...]`, o app só via "Steam" e liberava. Substituído por `drm.joinToString(", ") { it.name }` em todos os pontos — o `isShopAllowed` já tokenizava por vírgula
- **Filtro Epic vazava em chaves revendidas por terceiros:** `isShopAllowed` checava Epic apenas pelo `shop.name`, então um deal RDR2 vendido por Humble/GMG/Fanatical com `shop = "Humble Store"` e `drm = "Epic Games"` passava pelo filtro mesmo com Epic desativado. `drmTokenToStoreKey` agora reconhece tokens de DRM Epic. Lógica também unificada: o deal é bloqueado se a chave derivada do `shop.name` **ou** qualquer chave derivada de tokens de DRM estiver em `disabledStores`
- **Seletor de lojas (FilterBottomSheet) mostrava lojas desativadas até o TTL expirar:** `getStores()` cacheava a lista já filtrada por `disabledStores` — toggles em Configurações só refletiam após o cache expirar (~30 min). Cache passou a ser da lista RAW retornada pelo ITAD; o filtro `isStoreNameAllowed` é reaplicado em cada chamada
- **`getPopularDeals` ignorava `disabledStores` (causa raiz):** método que popula a seção "Mais populares" da Home usava filtro hardcoded `!contains("Epic") && (drm.isEmpty() || drm.contains("Steam"))`, ignorando completamente as preferências do usuário — toggles em Configurações não tinham efeito nessa seção independente de qualquer observação reativa. Substituído por `isShopAllowed(disabledStores)` lido a cada chamada
- **`PriceAlertWorker` bloco 2 ignorava `disabledStores`:** atualização de cache de preços para jogos sem alerta usava o mesmo filtro hardcoded, contaminando o `SavedGameDao` com preços de lojas que o usuário havia desativado. Trocado por `isShopAllowed(disabledStores)` reutilizando o set lido no início do worker
- **Filtros de loja não reativos em Home e Game Detail:** `HomeViewModel` observava apenas `keyshopEnabled` e `ignoredKeyshopGameIds`; `GameDetailViewModel` não observava preferências de loja. Toggles em Configurações só refletiam após recriar a tela. Adicionada observação de `getDisabledStores()` em ambos — Home recarrega `loadContent`, Game Detail recarrega apenas a lista de preços (sem refazer mídia/HLTB/ProtonDB/Twitch)
- **`isShopAllowed` vazava deals com DRM combinado:** quando o ITAD retornava `drm = "Steam, GOG Galaxy"`, a verificação `contains("Steam")` curto-circuitava para "permitido", ignorando o toggle GOG (e análogos para Ubisoft/EA/Blizzard/Microsoft/Rockstar). DRM agora é tokenizado por vírgula e cada token não-Steam é avaliado individualmente
- **Duplicação UI ↔ `ExcludedStoreKeys.ALL`:** lista de lojas em `SettingsScreen` era hardcoded e podia desincronizar com a fonte canônica, crashando em `setStoreDisabled` via `require(...)`. Tela passou a consumir `ExcludedStoreKeys.ALL` diretamente

---

## [v1.25.3] — 2026-05-22

### Adicionado
- **Shimmer na aba Deals:** substituído o `CircularProgressIndicator` em branco pelo `GameCardSkeleton` (6 cards em grid / 5 em lista) durante o carregamento inicial — percepção de velocidade imediata enquanto a primeira página de deals é buscada

### Performance
- **`DealsPagingSource` — ATL em paralelo:** `getHistoryLow` (ITAD) agora inicia em paralelo com `enrichWithKeyshop` via `coroutineScope { async {} }`, ocultando até ~250ms de latência de rede por página
- **Batch de queries Room:** `GameDao.getByIds(List<String>)` adicionado; `DealsPagingSource` e `PopularDealsPagingSource` substituem N chamadas sequenciais `getById` por 1 query em lote
- **`getGameInfo` paralelo para steamAppId:** fallback de lookup de steamAppId para jogos ausentes do cache usa `async/awaitAll` em vez de loop sequencial (até 10× mais rápido para caches frias)
- **Prefs cacheadas por instância de PagingSource:** `keyshopEnabled`, `ignoredKeyshopGameIds` e `ggDealsKey` são lidos do DataStore uma única vez por PagingSource (não por página), via `ensurePrefsLoaded()`
- **Covers em lote no `PopularDealsPagingSource`:** loop N × `getById` para enriquecimento de capas substituído por `getByIds` batch

### Corrigido
- **`ApiKeyProviderImpl.safeFirst`:** corrigido para relançar `CancellationException` (structured concurrency) e capturar todos os outros `Exception` incluindo `CorruptionException` — versão anterior capturava apenas `IOException`, deixando DataStore corrompida propagar uncaught
- **`ZoomableDescriptionImage`:** cap de decodificação aumentado de 1600×1600 para **2400×2400** — reduz o fator de upscaling a 5× zoom de 3.4× para 2.25×, melhorando a nitidez ao fazer pinch-zoom em screenshots de descrição

---

## [v1.25.2] — 2026-05-22

### Corrigido
- **Hardening anti-crash em `MainActivity.onStart`:** leitura de DataStore (`isPushEnabled().first()`) agora envolve em `runCatching` — mesmo padrão aplicado em `GameDetailViewModel` no v1.25.1; uma `CorruptionException` na abertura do app não mais derruba a Activity
- **`MyListViewModel`:** adicionado `.catch{}` nos 4 flows DataStore (`observeViewMode`, `observeKeyshopEnabled`, `observeSort` ×2) e `runCatching` no `ViewMode.valueOf` — corrupção de preferência não mata a tela silenciosamente
- **`ApiKeyProviderImpl`:** todas as 6 leituras `.first()` de DataStore agora retornam `null` em caso de falha (`runCatching`) em vez de propagar `IOException` para interceptors OkHttp
- **`GameRepositoryImpl.fetchRawgScreenshots`:** `.first()` movido para dentro do `try/catch` que já protegia o restante do fluxo
- **`BestOfferResolver`:** removidos 2 `!!` desnecessários; smart cast cobre o branch `useKeyshop`
- **`PopularDealsPagingSource`:** substituída cadeia `cached!!.coverUrl!!` por safe call — à prova de refatorações futuras na guarda

### Performance / cache de memória
- **Coil 3 `ImageLoader` customizado:** `DealHunterApp` implementa `SingletonImageLoader.Factory` com cache de memória cap em **20% do heap** (vs 25% default) e cache em disco de **100 MB** — reduz pressão em devices com pouca RAM
- **`ZoomableDescriptionImage`:** screenshots Steam grandes (até 3840×2160) são downsampleadas para 1600×1600 antes da decodificação — elimina vetor de OOM em visualizador de imagens da descrição
- **`Pager` de busca e deals:** adicionado `maxSize = 200` — scroll profundo não retém mais todas as páginas em memória
- **Caches in-memory de Twitch / SteamPlayers / ProtonDB:** `ConcurrentHashMap` substituído por `LruCache(maxSize = 100)` — entradas frias são evictadas automaticamente em sessões longas

---

## [v1.25.1] — 2026-05-22

### Adicionado
- **Infra de diagnóstico de crash:** `CrashReporter` global instala `Thread.setDefaultUncaughtExceptionHandler` que persiste o stack trace (timestamp, versão, device, thread, trace completo) em `filesDir/crash_log.txt`, mantendo os últimos 5 crashes; expõe `FileProvider` para compartilhar o log
- **Card "Diagnóstico" em Configurações:** exibe se há log de crash, com botões "Ver", "Compartilhar" (via `Intent.ACTION_SEND`) e "Limpar". Quando vazio, indica explicitamente que nenhum crash foi registrado

### Corrigido
- **Hardening do fluxo de detalhe de jogo (potencial crash ao selecionar jogo na busca):** removidos `!!` (non-null assertions) inseguros em `GameRepositoryImpl` (preço keyshop, vouchers, agrupamento de cupons, enriquecimento de capas) e `GameDetailScreen` (cópia de cupom). Adicionado `.catch{}` ao flow `getSavedGames` em `GameDetailViewModel.checkIfSaved` e try/catch interno no `_dlcNavEvent.collect` — uma falha pontual de IO/DB não derruba mais a tela inteira

---

## [v1.25.0] — 2026-05-17

### Adicionado
- **Conquistas Steam — lista completa no detalhe do jogo:** botão "Conquistas (N)" abre um `ModalBottomSheet` com a lista completa de conquistas do jogo, ordenada por percentagem de desbloqueio global (maior → menor); exibe nome localizado em PT-BR, descrição e ícone
- **Descrições de conquistas ocultas incluídas:** dados carregados via `IPlayerService/GetGameAchievements/v1/` — endpoint público da Steam que retorna a descrição mesmo de conquistas marcadas como `hidden: true`, sem necessidade de qualquer chave de API
- **Percentagem de desbloqueio global** exibida à direita de cada conquista
- **Shimmer de loading** enquanto as conquistas são buscadas; fallback para destaques do `appdetails` (até 10 itens com ícone e nome) se a requisição falhar

### Alterado
- **Botão de conquistas reposicionado:** exibido acima da seção "Sobre o jogo" em vez de abaixo dos requisitos do sistema

### Removido
- **Steam Web API key removida do sistema:** key, card de configurações, `ApiKeyDataStore`, `ApiKeyRepository` e `ApiKeyProviderImpl` relacionados excluídos — não é mais necessária para nenhuma funcionalidade
- **Card RAWG removido de Configurações:** a RAWG key não estava sendo usada para conquistas; o uso residual para screenshots de jogos não-Steam é mantido internamente sem exposição ao usuário

### Corrigido
- **Ícones das conquistas não carregavam:** URL de ícone construída com CDN incorreto (`steamcommunity.akamai.steamstatic.com`); corrigido para `steamcdn-a.akamaihd.net`
- **DTO de percentagens retornava sempre vazio:** `GetGlobalAchievementPercentagesForApp/v0001/` retorna `{ achievementpercentages: { achievements: { achievement: [...] } } }` com `percent` como String — DTO assumia array direto e Float, causando falha silenciosa de desserialização

---

## [v1.24.0] — 2026-05-17

### Adicionado
- **Steam categories no detalhe do jogo:** chips de recursos (`AssistChip` com ícones Material) exibidos em `FlowRow` colapsável logo abaixo dos chips de gênero; cabeçalho "Recursos (N)" com ícone `Extension` clicável em toda a linha, recolhido por padrão
- **Ícones Material mapeados por ID Steam:** 18 categorias mapeadas (Single-player, Multijogador, Cooperativo, JxJ on-line, Remote Play Together, Tela dividida, HDR Disponível, Compartilhamento em família, Steam Cloud, Cartas Colecionáveis, Suporte a controle, Remote Play no celular/tablet/TV, etc.); fallback por correspondência de texto em PT-BR para IDs desconhecidos
- **Filtro automático de acessibilidade:** categorias de acessibilidade Steam removidas da exibição, filtrando por ID (64, 66, 68, 69, 70, 74, 79) e por palavras-chave na descrição ("legenda", "daltônico", "contraste", "narrador", "acessibilidade", etc.)
- **Separador visual** (linha fina) entre chips de gênero e a seção de categorias Steam

### Banco de dados
- **Room versão 20 → 21:** migration `MIGRATION_20_21` adiciona colunas `steamCategories` (TEXT JSON), `achievementsTotal` (INTEGER) e `achievementsHighlighted` (TEXT JSON) à tabela `games`; força refetch de jogos Steam (`UPDATE games SET cachedAt = 0 WHERE steamAppId IS NOT NULL`)

---

## [v1.23.2] — 2026-05-16

### Corrigido
- **Alertas disparavam em keyshop mesmo com opção desativada no jogo:** `PriceAlertWorker` adicionava o preço da keyshop à comparação sem checar `keyshopEnabled` (global) nem `ignoreKeyshopFromBestPrice` (por jogo); o Worker agora aplica o mesmo gate que `BestOfferResolver` e `MyListViewModel` já faziam

---

## [v1.23.1] — 2026-05-15

### Corrigido
- **Vídeo preto antes do primeiro frame ("Sobre o jogo"):** poster posicionado sobre o `AndroidView` (SurfaceView renderiza abaixo da janela, poster atrás nunca seria visível); shutter do `PlayerView` configurado como transparente; `isVideoReady` ligado em `onRenderedFirstFrame` — poster some ao primeiro frame, permanece como fallback se o vídeo falhar; `Player.Listener` adicionado para log de erros via Timber
- **Vídeos MP4 com dimensões não-múltiplas de 16 produziam frames pretos no Samsung:** hardware decoder Samsung aplica crop rectangle incorretamente em H.264 (ex.: 616×250 codificado como 624×256); parser agora prefere **WebM/VP9** sobre MP4 (`<source type="video/webm">` tem prioridade); VP9 não exige alinhamento de bloco e não tem moov-at-end
- **Fallback para software decoder em vídeos MP4:** `setEnableDecoderFallback(true)` no `DefaultRenderersFactory` do player inline — vídeos que falham no decodificador de hardware fazem fallback automático para software decoder
- **Parser descartava clipes WebM/VP9:** o seletor de `<source>` aceitava apenas `video/mp4`; agora tenta WebM → MP4 → qualquer source → fallback regex, com poster como placeholder quando nenhum source é extraível

### Adicionado
- `coil-gif` adicionado como dependência em `core/ui` (suporte a imagens GIF animadas via Coil)

---

## [v1.23.0] — 2026-05-13

### Adicionado
- **Short description:** tagline curto do topo da página Steam (`short_description` do `api/appdetails`, `l=brazilian`) exibido na aba do jogo acima das tags de gênero
- **"Sobre o jogo":** seção expansível com `detailed_description` da Steam; HTML parseado em blocos texto + imagem + vídeo; imagens clicáveis com zoom; vídeos (`<video>` tags) reproduzidos inline com ExoPlayer (auto-play, muted, loop); "Mostrar menos" rola de volta ao início da seção
- **Requisitos do Sistema:** nova seção colapsável abaixo de "Sobre o jogo" com blocos "Mínimos" e "Recomendados" extraídos de `pc_requirements` do `api/appdetails`
- **Zoom em imagens do "Sobre o jogo" e na capa:** toque abre overlay fullscreen com zoom/pan até 5×, rotação livre, barras do sistema escondidas em landscape e BottomNavBar oculta
- **Avaliações Steam:** nova seção com duas linhas — Global e Português (BR) — com label, percentual, barra de progresso e contagem; endpoint `appreviews/{appId}` (`purchase_type=steam`, `filter_offtopic_activity=1`); label derivado do `review_score` (1-9) da Steam
- **`BestOffer` + `BestOfferResolver`:** modelo unificado de melhor oferta (loja oficial ou keyshop); elimina duplicação entre `BestOfferCard` e botão de compartilhar
- **`SteamUserReviews`** — domain model efêmero para avaliações Steam com split global/pt-BR
- **`SteamAppReviewsDto`** — novo DTO para o endpoint `appreviews`
- **Créditos atualizados:** Steam adicionada ao "Powered by" na tela de configurações

### Corrigido
- **Compartilhar oferta não detectava keyshop:** `ShareUtil` agora recebe `BestOffer` — compartilha URL e preço do keyshop quando é a melhor oferta
- **Reviews nunca apareciam:** fonte migrada do ITAD para o endpoint `appreviews` da própria Steam; comparação de `source` case-insensitive; `getSteamUserReviews` usa `supervisorScope` para isolar falhas das chamadas paralelas
- **Seção "Sobre o jogo" sumia intermitentemente:** `fetchSteamMedia` aplicava `Html.fromHtml()` na description antes de salvar, destruindo as tags `<img>` e `<video>`; corrigido para salvar HTML cru (migration 18→19 limpa registros corrompidos)
- **"Mostrar mais" não aparecia em descrições com apenas vídeos:** `isExpandable` agora considera `DescriptionBlock.Video`
- **Description em memória não atualizava:** `loadMedia()` agora re-lê e propaga `description` do DB após enriquecimento
- **Retry não limpava estados async:** `loadAll()` reseta `steamUserReviews`, `hltbTimes`, `protonDbReport`, `twitchStreams`, `steamPlayerStats` e `keyshopPrice` ao iniciar

### Alterado
- `GameEntity` ganhou `shortDescription`, `description` (HTML cru), `steamScore`, `steamText`, `steamReviewCount`, `minimumRequirements`, `recommendedRequirements`
- `SteamStoreApiService` adicionou `appreviews/{appId}` e `pc_requirements` em `appdetails`
- `SteamAppDetailsDto` adicionou `shortDescription`, `detailedDescription`, `pcRequirements`
- Regex de `parseDescriptionBlocks` movidos para `val` top-level (compilados uma vez)
- Banco de dados: versão 14 → 20 (migrations 14→15→16→17→18→19→20)

---

## [v1.22.0] — 2026-05-12

### Alterado
- **Carrossel de mídia reposicionado:** exibido logo acima do card "Melhor Oferta" em vez de logo abaixo do banner da capa; agora tem padding lateral de 16 dp e bordas arredondadas (8 dp), alinhado ao estilo visual dos demais cards da tela

---

## [v1.21.0] — 2026-05-12

### Adicionado
- **Trailers no detalhe do jogo:** carrossel de mídia exibe trailers (thumbnail + ícone Play) antes das screenshots; trailers buscados da página da loja Steam via scraping de `gamehighlight_desktopcarousel[data-props]` (DASH h264 `.mpd`, compatível com ExoPlayer)
- **MediaViewer expandido:** `MediaViewerViewModel` com `SavedStateHandle`; suporte a trailers DASH (ExoPlayer + `media3-exoplayer-dash`), zoom/pan em imagens (até 5×), swipe entre itens; botão Voltar sempre visível; overlay com contador auto-hide (3s)
- **Fullscreen em landscape no MediaViewer:** barras do sistema escondidas via `WindowInsetsControllerCompat`; BottomNavBar oculta quando em `MediaViewer`; `android:configChanges` na MainActivity evita recriação da Activity na rotação (ExoPlayer sobrevive)
- **Pico histórico de todos os tempos em Jogadores Online:** `SteamPlayerStats.peakAllTime` via `SteamChartsMapper.toPeakAllTime()` (máximo da série histórica completa), exibido em linha separada
- **`HltbEndpointResolver`:** descoberta dinâmica do path do endpoint do HowLongToBeat por parsing de chunks JS do Next.js; resiliente a rotações de URL sem release do app; fallback `api/s/`
- **`GameTrailer`** modelo de domínio `@Immutable` com `name`, `thumbnailUrl`, `mp4Url`
- **Banner da capa** no topo da tela de detalhe do jogo (aspect ratio 16:9, acima do carrossel de mídia)
- **Rotação portrait-locked** em todas as telas; `MediaViewerScreen` desbloqueia para landscape

### Alterado
- `GameEntity` ganhou `releaseDate` (epoch millis), `trailers` (JSON `List<GameTrailer>`); `trailerUrls` mantido como campo obsoleto para compatibilidade de schema
- `SteamStoreApiService.getAppDetails` usa `l=english` — garante retorno do campo `movies[]` (ausente em `l=brazilian`)
- `SteamStoreApiService` adicionou `getAppStorePage(appId)` para scraping de trailers da loja Steam
- Cliente Steam Store ganhou interceptor de cookies (`birthtime`, `wants_mature_content`) para contornar age-gate (ex: The Witcher 3)
- `getGame` preserva `screenshotUrls`, `trailers` e `rawgId` ao fazer upsert após expiração de TTL
- Tags de gênero usam `FlowRow` — quebra linha quando não cabe (antes ficavam na vertical)
- Indicadores do carrossel usam janela deslizante de 5 bolinhas (era fixo em 8)
- `SteamPlayersSection` exibe `peakAllTime` em linha separada abaixo dos picos 24h/30d

### Corrigido
- Trailers não apareciam para jogos com age-gate (Witcher 3, GTA V, etc.) por falta de cookies na requisição HTTP
- Vídeo reiniciava do início ao girar o telefone (activity recriada sem `configChanges`)
- `detectTransformGestures` bloqueava swipe horizontal do pager mesmo sem zoom ativo
- `getGame` sobrescrevia `trailers` e `screenshotUrls` com array vazio a cada expiração de cache (24h)
- `SteamMovieDto.mp4`/`webm` declarados como `JsonElement?` para aceitar `false` (booleano) retornado pela Steam quando formato indisponível

### Banco de dados
- Room versão **14** (era 9); migrations `9→10` a `13→14` adicionadas (ver `BANCO_DE_DADOS.md`)

---

## [v1.20.0] — 2026-05-11

### Adicionado
- **Filtro de lojas por plataforma — menu expansível em Configurações**: seção "Lojas e Plataformas" com card expansível mostrando 6 toggles individuais (Epic Games Store, GOG, Ubisoft Connect, EA App / Origin, Battle.net, Microsoft Store). Modelo **opt-out**: todas as lojas visíveis por padrão, o usuário desativa individualmente as que não quer ver. Header dinâmico indica quantas estão desativadas.
- **Correspondência por DRM em vez de nome de loja**: os toggles controlam o *tipo de DRM*, não só o nome da loja. Ex.: toggle GOG inclui qualquer loja com "GOG Galaxy" DRM, não apenas lojas chamadas "GOG". Lojas com DRM de plataforma desconhecida (Humble, itch.io) ficam visíveis por padrão.
- **Filtro de loja no Deals — Opção 1 (melhor preço)**: ao filtrar por uma loja específica (ex: Humble Store), apenas jogos onde aquela loja tem o menor preço são exibidos. Para cada página de resultados, busca todos os preços via `games/prices/v3` e exclui jogos onde outra loja ou keyshop é mais barato.
- **`StoreFilterUtil.kt`** (novo): funções centralizadas `isShopAllowed(shopName, drmName, disabledStores)` e `isStoreNameAllowed(storeName, disabledStores)` usadas em `GameRepositoryImpl`, `DealsPagingSource`, `PopularDealsPagingSource` e `PriceAlertWorker`.

### Alterado
- Modelo de dados: `epicEnabled: Boolean` + `nonSteamPlatformsEnabled: Boolean` substituídos por `disabledStores: Set<String>` em `DealsFilter`, `DealsUiState`, `SettingsUiState` e `UserPreferencesDataStore` (key `"disabled_stores"`).
- `FilterBottomSheet` de Deals agora recebe `keyshopEnabled: Boolean` — o chip "Keyshop" só aparece quando GG.deals está habilitado em Settings.
- `DealsViewModel`: `availableStores` agora é atualizado reativamente quando as configurações de plataforma mudam (sem nova chamada de rede). `keyshopEnabled` adicionado ao `DealsUiState` e observado para remover "keyshop" dos filtros ativos quando desativado.
- `versionCode` 18 → 19, `versionName` 1.19.0 → 1.20.0.

### Corrigido
- **Offers de keyshop aparecendo ao filtrar por loja específica**: `enrichWithKeyshop` rodava antes do filtro de loja e substituía `storeName = "Keyshop"` mesmo quando o usuário tinha selecionado uma loja diferente. Agora a substituição é usada para detectar se keyshop ganhou, e `filterToStoreLeader` exclui esses deals.
- **Lojas desativadas em Settings continuavam aparecendo no seletor de lojas do Deals**: `loadStores()` era chamado apenas no `init`; agora `availableStores` é re-filtrado sempre que `disabledStores` muda.

---

## [v1.19.0] — 2026-05-11

### Adicionado
- **Filtro de plataformas configurável em Configurações** (nova seção "Lojas e Plataformas"): dois toggles permitem incluir **Epic Games Store** e **Outras plataformas** (GOG, Ubisoft Connect, EA App, Battle.net, Microsoft Store) nos resultados de deals, detalhe de jogo e alertas de preço. Por padrão ambos permanecem desativados, preservando o comportamento anterior (apenas Steam/DRM-free).
- **Token IGDB auto-renovado**: `IgdbTokenAuthenticator` detecta resposta 401 e renova o token Twitch OAuth automaticamente via `TwitchOAuthApiService` (endpoint `id.twitch.tv/oauth2/token`). Requer `igdb_client_secret` salvo nas configurações de API keys. Resolve o problema de trailers e streams que param de aparecer após ~60 dias de inatividade.
- **Splash Screen nativa Android 12+** via `core-splashscreen` API. Tema `Theme.DealHunter.Splash` com fundo `#080B14` e ícone do launcher.

### Corrigido — Crashes e Estabilidade
- **Loop de crashes "apresenta falhas contínuas"**: `PriceMonitorService` era iniciado de coroutine em `DealHunterApp.onCreate()` com o processo em background, lançando `ForegroundServiceStartNotAllowedException`. Corrigido: service agora usa `START_NOT_STICKY` e é iniciado apenas de `MainActivity.onStart()`.
- **Alarme de alertas disparando em horário errado / a cada 1 segundo**: `NextRunCalculator` com grace period invertido produzia `delayMs` negativo clampado para 1 s, causando loop de re-agendamento. Lógica reescrita para garantir target sempre estritamente no futuro.
- **Alarmes perdidos após atualização do app**: `BootReceiver` agora escuta `MY_PACKAGE_REPLACED` (Android cancela todos os alarmes em cada update).
- **`runBlocking` em receptores BroadcastReceiver**: `PriceAlertAlarmReceiver` e `BootReceiver` usavam `runBlocking` no main thread (risco de ANR). Substituído por `goAsync()` + `CoroutineScope(IO)`.
- **Race condition no cold start**: interceptors de API liam credenciais via `runBlocking` em cada request HTTP. Refatorados para usar snapshot síncrono em memória (`getXxxSync()`); `ApiKeyDataStore.warmup()` é chamado antes de qualquer request de rede.
- **Navegação com `gameId` inválido**: deep link `dealHunter://game/` (sem path) lançava `IllegalArgumentException` no Navigation. `navArgument("gameId")` agora tem `nullable = true`; `GameDetailViewModel` exibe estado de erro em vez de crashar.
- **`DealsViewModel._filtersFlow`**: toggle de keyshop/plataformas não atualizava a lista. `StateFlow` deduplica por equals — substituído por `Pair<revision, filter>` com `AtomicInteger` para forçar re-emissão.
- **`toggleSave` duplicado**: botão "Salvar" voltava para estado "não salvo" se operações secundárias falhavam, mas o jogo já estava no DB. `isSaved = true` agora é definido logo após o insert principal.
- **Busca mostrando "nenhum resultado"** após restauração de processo: query restaurada do `SavedStateHandle` não deveria disparar busca automática. `SearchViewModel` usa `combine(query, hasUserInteracted)` para evitar o falso negativo.
- **`checkIfSaved` desatualizado**: botão Bookmark no GameDetail mostrava estado obsoleto ao voltar de outra tela. Agora observa `getSavedGames()` de forma reativa via `distinctUntilChanged`.
- **Badge "GRÁTIS" falsa em jogos sem dados de preço**: exige `cut == 100` além de `price == 0.0`.
- **Comparação de moeda cruzada** (keyshop USD vs ITAD BRL): `BestOfferCard`, `SavedGameCard`, sort da MyList, `PriceAlertWorker.withKeyshop` e `MyListViewModel.pricesWithKeyshop` agora verificam compatibilidade de moeda antes de comparar.
- **Formatação de moeda em notificações**: `"%.2f".format(amount)` usava locale do device; substituído por `String.format(Locale.US, ...)`.
- **HomeScreen: seções sumindo silenciosamente**: `DealsRowSection` agora exibe "Nenhum deal disponível no momento" quando a API retorna lista vazia.
- **`EventCalendarRepositoryImpl`**: quando fetch retornou lista vazia (eventos passados), `getOrNull()` retornava `emptyList()` impedindo fallback para embedded. Corrigido.
- **Sort PRICE DESCENDING colocava jogos sem dados no topo**: substituído `Double.MAX_VALUE` por `-1.0`.
- **Toggle de keyshop não atualizava deals**: `syncFilters()` emitia mesmo `DealsFilter` sendo ignorado pelo `StateFlow`. Corrigido com revisão incremental.
- **`EventsViewModel`**: sem `try/catch`, uma falha de IO deixava `isLoading = true` para sempre.
- **`GameDetailViewModel.loadAll/retry`**: `retry()` não cancelava job anterior, acumulando N×M coroutines escrevendo no `_uiState`. Corrigido com `loadAllJob?.cancel()`.
- **`HomeViewModel.loadContent`**: `CancellationException` era capturada como `UiState.Error`. Separada com `catch (e: CancellationException) { throw e }` + `finally { isRefreshing = false }`.
- **`DealsPagingSource`**: `getRefreshKey` podia retornar chave negativa → HTTP 400 no pull-to-refresh. Corrigido com `coerceAtLeast(0)`.
- **`HltbRepositoryImpl.doSearch()`**: chamava `currentSession()` 3 vezes separadas, podendo misturar tokens de sessões diferentes em race condition. Snapshoteado em `val s = currentSession()`.
- **`NotificationConfigDataStore.getSchedule()`**: `DayOfWeek.of(it)` sem `try/catch` crashava com DataStore corrompido. Envolto em `runCatching`.
- **`PriceAlertPreferences.getGlobalAlert()`**: `AlertType.valueOf(type)` sem `try/catch`. Corrigido.

### Corrigido — Qualidade e Robustez
- **ProGuard rules** completas para build release: Room `@Entity`/`@Dao`/`@TypeConverter`, `@HiltWorker`/`@AssistedInject`, interfaces Retrofit com anotações HTTP; drawable `ic_notification` declarado em `res/raw/keep.xml` para não ser removido pelo shrinker.
- **Backup rules** corrigidas: `dealhunter_api_keys.xml`, Room DB e DataStores excluídos do Auto Backup (restauração em outro device crashava por chave Android Keystore inexistente).
- **OkHttp timeouts**: todos os 11 clientes agora têm `connectTimeout=10s`, `readTimeout=15s`, `writeTimeout=15s`, `callTimeout=30s`.
- **`HttpLoggingInterceptor`**: `Level.NONE` em release (evita vazamento de API keys em URLs logadas); `Level.BASIC` em debug com `redactHeader` para `Authorization` e `Client-ID`.
- **`RateLimitInterceptor`**: clamp de `Retry-After` a 30 s + jitter aleatório (evita thundering herd).
- **`PriceAlertWorker`**: `setForeground(getForegroundInfo())` chamado no início de `doWork()` para compatibilidade Android 14+; `BackoffPolicy.EXPONENTIAL 5min`; cap de 5 tentativas.
- **`PriceAlertScheduler.enqueueWorker()`**: `setExpedited(RUN_AS_NON_EXPEDITED_WORK_REQUEST)` para execução imediata após alarme.
- **`PriceHistoryDao.upsertAll`**: envolvido em `@Transaction`.
- **`SavedGameDao.updatePricesBatch`**: `@Transaction` evita N writes individuais e N emissões do Flow.
- **Room FK CASCADE**: `DealEntity.gameId` → `games.id ON DELETE CASCADE` com `PRAGMA foreign_keys=ON` em `onOpen`.
- **`USE_EXACT_ALARM`** adicionado ao manifest (concedida em instalação, sem permissão runtime em Android 14+).
- **Flows sem `.catch {}`** em `HomeViewModel`, `DealsViewModel`, `SettingsViewModel` (13 flows): todos protegidos contra `IOException` de DataStore.
- **`RecentGameShortcutUpdater`**: `pushDynamicShortcut` envolto em `runCatching`; `DealHunterApp.appScope` flow de shortcuts com `.catch`.
- **`DealHunterApp.schedule()`**: envolto em `runCatching` com log.
- **`SearchViewModel`**: usa `SavedStateHandle.getStateFlow("query")` para sobreviver a process death; `hasUserInteracted` evita busca automática em restore.
- **`PriceAlertDialog`**: campos do formulário migrados para `rememberSaveable` (sobrevivem à rotação).
- **`SettingsViewModel`**: helper `launchAndCollect` com `.catch` protege todos os 13 flows.
- **`DealsViewModel`**: Flow de paginação usa `flatMapLatest + cachedIn` uma única vez; filtros mesclados em `syncFilters()`.
- **`GameDetailViewModel.dlcNavEvent`**: `MutableSharedFlow` com `extraBufferCapacity=1, DROP_OLDEST` evita bloqueio.
- **`MyListViewModel.sortGames`**: guard de moeda em DISCOUNT e PRICE para keyshop em USD.
- **`DealsPagingSource.MAX_EMPTY_PAGES`**: 3 → 8 para tolerar filtros restritivos de loja.
- **`NavGraph`**: `autoVerify="false"` em schemes `dealHunter://` (App Links não se aplica a schemes custom).
- **Backup rules** e **data_extraction_rules**: configurados corretamente para excluir dados sensíveis.
- **Locale PT-BR fixo** nas 3 formatações de data em `GameDetailScreen`.
- **`items()` com `key`** em `AllTimeLowSection`, `CriticsSection`, `F2PSection`, `FreeGamesSection`.
- **`AsyncImage`** com `placeholder`/`error` em `GameDetailScreen`.
- **`openUri`**: helper `openUriSafe` com Toast em `ActivityNotFoundException` em `FreeGamesScreen`.
- **`ShareUtil` e battery optimization intent**: `runCatching` em ambos.
- **Splash Screen** sistemica correta no Android 12+ via `installSplashScreen()`.
- **Status bar icons**: `enableEdgeToEdge(SystemBarStyle.dark(...))` — ícones sempre brancos (app é dark-only).
- **`onNewIntent`** em `MainActivity`: `setIntent(intent)` + `navController.handleDeepLink(intent)` para deep links com app aberto.
- **`onStart`**: `onStartJob?.cancel()` evita múltiplas coroutines paralelas de `startForegroundService`.

### Alterado
- `versionCode` 17 → 18, `versionName` 1.18.0 → 1.19.0.
- DB versão 8 → 9 (`exportSchema = true`, schemas em `core/data/schemas/`).
- `READ_EXTERNAL_STORAGE` removido do manifest (sem uso real no código).
- `ApiKeyDataStore`: `getXxxSync()` faz fallback para `prefs` direto se `warmup` não completou.
- `PriceMonitorService.onStartCommand()`: `START_STICKY` → `START_NOT_STICKY`.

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
