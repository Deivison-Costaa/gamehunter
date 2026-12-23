# Plano de correções — GameHunter (geral)

- **Status:** Aprovado parcialmente em 2026-12-23: ondas 1 a 3 (decisões D1, D3, D4, D7, D11, D12 respondidas; as demais seguem a recomendação). Ondas 4 a 8 aguardam nova aprovação
- **Base:** `relatorio.md` aprovado em 2026-12-23 (89 apontamentos: 16 Alta, 42 Média, 31 Baixa)
- **Branch sugerida:** `revisao/2026-12-17-geral`, criada a partir de `fix/crashes` (commit `9b62237`, v1.25.14)

## 1. Estratégia

**Ordem das ondas.** Você pediu que o plano priorize o que o usuário sente primeiro. Mas nenhuma correção tem rede de segurança hoje: 22 dos 101 testes falham, o CI não roda na branch de trabalho e as regras de alerta, as migrações e os PagingSources não têm teste. Por isso a ordem é:

| Onda | Objetivo | O que o usuário ganha |
| --- | --- | --- |
| 1 | Rede de segurança e "app que não abre" | Fim dos crashes de abertura (banco v1/v2, DataStore corrompido, caractere invisível na chave) |
| 2 | O que o usuário vê errado hoje (esforço P) | Botão "Configurar agora" funciona, preços e selos certos na aba Ofertas, erros em português, detalhe com "Tentar novamente", alerta sem 0% nem vírgula perdida |
| 3 | Worker de alertas confiável | Alerta do dia deixa de se perder; sem duplicatas; Minha Lista sem snapshot parcial; aviso quando os alertas param |
| 4 | Chaves de API e segurança | "Testar" chave não corrompe a configuração; chaves não somem; APK debug não substitui o release |
| 5 | Regras de preço no domínio | Selos, descontos e melhor oferta iguais em todas as telas (causa de metade dos achados de corretude) |
| 6 | Desempenho, mídia e rede | Vídeos sem travar, refresh da Minha Lista rápido, app não parece travado em 429 |
| 7 | Acessibilidade, UX e dados do usuário | TalkBack, contraste, alvos de toque, deep link, exportar/importar dados |
| 8 | Limpeza, testes, observabilidade e documentação | Código morto removido, diagnóstico útil, CI e documentação em dia |

A Onda 2 vem antes da 3 a 5 porque são correções de esforço P, de alto impacto e isoladas. Cada uma ganha seu teste antes. A Onda 5 (centralizar as regras de preço) é a de maior risco e só começa depois de a Onda 2 e a Onda 3 terem criado testes de caracterização das áreas que ela vai mexer.

**Premissas já decididas** (relatório, seção 4): distribuição só por APK para um círculo pequeno; `PriceMonitorService` removido; dedup por ciclo agendado com renotificação se o preço cair; código morto removido com `DROP` das tabelas; "Testar" chave sem persistir (Q5); selo de keyshop contra o mínimo do canal keyshop (Q6); alerta percentual de 5% a 100% com padrão de 50% (Q7); snapshot da Minha Lista com todas as lojas (Q8); regras de preço em `core:domain`, funções puras (Q9); `alert_log` não é gravado se as notificações estão negadas (Q10); strings novas vão para `strings.xml` (Q11); nomenclatura DealHunter/GameHunter mantida (Q12).

**Como será verificado.** Em cada passo vale `references/prevencao-regressoes.md`: análise de impacto, teste que falha antes (bug) ou teste de caracterização que passa antes e depois (refatoração), menor mudança possível, comparação com a linha de base. Ao fim de cada onda: suíte completa, detekt, ktlint e build comparados com a linha de base, e um **roteiro de verificação manual** entregue a você. Neste ambiente não há aparelho nem emulador, então os fluxos que dependem de tela, de FGS, de TalkBack ou de Android 8–13 só podem ser verificados por você com o roteiro. Não vou afirmar que foram verificados sem isso.

**Escala.** São ~80 passos. Recomendo aprovar as ondas 1 a 3 já (valor imediato e proteção), e as demais na sequência, porque o plano se ajusta ao que as primeiras ondas revelarem. Como a skill pede, paro ao fim de cada onda.

## 2. Proteção contra regressões

- **Linha de base:** registrada na Fase 1 e repetida no início da execução (comandos em `execucao.md`). `./gradlew testDebugUnitTest detekt ktlintCheck assembleDebug --continue`: build, detekt e ktlint OK; **101 testes, 79 passam e 22 falham** (`ProtonDbRepositoryImplTest` 7, `SteamPlayersRepositoryImplTest` 7, `TwitchRepositoryImplTest` 8, por `android.util.LruCache` não mockado). Essas 22 falhas são preexistentes; o passo 1.1 as corrige, e só ele.
- **Cobertura de testes nas áreas afetadas:**

| Área | Cobertura hoje | Proteção prevista antes de mexer |
| --- | --- | --- |
| Regras de alerta (`CheckPriceAlertsUseCase`, worker) | Nenhuma | Testes de caracterização do use case (passo 2.8) e do worker extraído (3.3) |
| PagingSources de Deals e Em alta | Nenhuma | Testes de caracterização com `ItadApiService` e `GgDealsApiService` falsos (2.4) |
| `GameRepositoryImpl` (preços, cache, fallback) | Nenhuma | Golden master de saídas para entradas representativas (5.1) |
| Migrações Room | Nenhuma | `MigrationTest` em `androidTest` (1.4); **não roda neste ambiente**, exige aparelho ou emulador |
| ViewModels e UI Compose | Nenhuma | Testes pontuais nos passos que os alteram; roteiro manual |
| Repositórios de rede (Steam, ProtonDB, Twitch) | Parcial (22 quebrados) | Corrigidos em 1.1 |

- **Fluxos críticos que não podem quebrar:**

| Fluxo | Como será verificado ao fim das ondas |
| --- | --- |
| Abrir o app já instalado (atualização sobre uma instalação existente, banco v21 → v22 → v23) | `MigrationTest` (você roda no aparelho) + roteiro: instalar a versão atual, popular a Minha Lista, instalar a nova por cima e conferir que nada se perdeu |
| Configurar as chaves e carregar a Home | Roteiro manual (chave ITAD válida, inválida e vazia); testes unitários do repositório de chaves |
| Aba Ofertas: rolar, filtrar por loja, ordenar | Testes dos PagingSources + roteiro manual com filtro de loja e "Em alta" |
| Detalhe do jogo: preços, melhor oferta, histórico, selos | Golden master do repositório + roteiro manual (um jogo com keyshop, um sem, um grátis) |
| Salvar jogo na Minha Lista e atualizar preços | Testes do ViewModel e do repositório + roteiro manual |
| Criar alerta e receber a notificação | Testes do use case e do runner extraído do worker + roteiro manual (alerta com limite alto para disparar em seguida) |
| Reproduzir trailer e vídeos da descrição | Roteiro manual (Onda 6) |

- **Mudanças de contrato público ou de dados persistidos neste plano** (todas explícitas aqui, conforme a regra da skill):

| Mudança | Passo | Compatibilidade |
| --- | --- | --- |
| Migração Room 2→3 corrigida (6 colunas em `alert_log`) | 1.5 | Aditiva; só afeta quem tem banco v1/v2. Hoje esses usuários travam |
| Migração Room 21→22: coluna `saved_games.keyshopUpdatedAt` (`INTEGER NOT NULL DEFAULT 0`) | 3.9 | Aditiva; `0` = "preço keyshop de data desconhecida" |
| Migração Room 22→23: `DROP` de `deals`, `wishlist`, `search_history`, `price_history` | 8.1 | Destrutiva por decisão do usuário (Q4); só depois de o código sair do app. Sem volta para quem instalar |
| Remoção do `PriceMonitorService`, da permissão `FOREGROUND_SERVICE_DATA_SYNC` (se nada mais a usa) e do toggle na tela de Configurações | 3.4 | Decisão Q2 |
| Remoção da config de e-mail/WhatsApp do DataStore `notification_config` | 8.1 | Decisão Q4 |
| Nova preferência `allow_mature_content` (padrão ligado) no DataStore `user_preferences` | 4.8 | Aditiva; o padrão preserva o comportamento atual |
| Novo esquema de deep link `dealhunter` (minúsculo), mantendo `dealHunter` | 7.7 | Aditiva |
| `applicationIdSuffix = ".debug"` no build debug | 4.1 | O debug passa a coexistir com o release; não afeta o release |
| Novo formato de arquivo de exportação/importação dos dados do usuário (versionado) | 7.9 | Novo contrato; só se D1 = A |
| `PagingData` de Deals passa a deduplicar por `gameId` | 2.10 | Interno ao app |

## 3. Decisões pendentes

Cada decisão tem uma recomendação. Sem resposta, sigo a recomendada e registro como premissa no `execucao.md`.

| # | Decisão | Opções | Recomendação | Afeta |
| --- | --- | --- | --- | --- |
| D1 | Como proteger os dados do usuário ao trocar de aparelho — **decidido: A** | A) Exportar/importar um arquivo JSON versionado, pelo seletor de arquivos do Android, e tirar o banco das exclusões de `device-transfer`<br>B) Separar os dados do usuário num segundo banco incluído no backup (mexe no esquema e nos DAOs)<br>C) A e B<br>D) Adiar | A. Resolve backup, troca de aparelho e reinstalação com pouca mudança estrutural | OPS-001 |
| D2 | Observabilidade em release | A) Buffer circular local de logs W/E, sem chaves, anexado ao "Compartilhar diagnóstico", mais ANRs e crashes nativos por `getHistoricalProcessExitReasons()` (API 30+)<br>B) Crashlytics ou Sentry, com consentimento (envia dados a terceiro)<br>C) Nada | A. Mantém o app sem envio de dados | OBS-001, OBS-003 |
| D3 | Vídeos da descrição da Steam — **decidido: A** | A) Poster com botão de play; só um vídeo toca por vez, pausado em `ON_STOP`<br>B) Autoplay só do vídeo visível, pausado em `ON_STOP`<br>C) Manter o autoplay de todos e só pausar em `ON_STOP` | A. Menos CPU, memória e dados móveis; muda o comportamento visível (deixa de autoplay) | PRF-001, FRT-003 |
| D4 | Assinatura do build debug — **decidido: A; a keystore é só do usuário, sem rotação** | A) Chave debug de cada máquina + `applicationIdSuffix = ".debug"`; `*.jks` e `*.p12` no `.gitignore`<br>B) A e rotação da chave de release por APK Signature Scheme v3, se a keystore circulou amplamente (passo manual seu) | A agora. Você decide sobre B depois de dizer quantas pessoas têm a keystore | SEG-001 |
| D5 | Armazenamento das chaves de API | A) Manter `security-crypto` e corrigir só a recuperação (apagar apenas em corrupção real, sem cair para texto puro)<br>B) Migrar para chave AES-GCM no Keystore com DataStore cifrado (ou Tink) | A nesta revisão. B é mais invasivo e protegido por migração única; fica "Adiado" em SEG-009 | SEG-004, SEG-009 |
| D6 | Renovação do token Twitch/IGDB (P1) | A) Pedir Client ID + Secret na UI e gerar o token no app<br>B) Só acrescentar o campo Secret<br>C) Remover o `IgdbTokenAuthenticator` e avisar na UI quando o 401 ocorrer | A | CNC-002, DOC-001 |
| D7 | Alerta de preço máximo com jogo grátis (P2) — **decidido: A** | A) Dispara quando `current == 0 && cut == 100`<br>B) Mantém como está (R$ 0 não dispara) | A. Vira o apontamento **COR-012** (Média), a ser acrescentado ao relatório com o aval deste plano | CheckPriceAlertsUseCase |
| D8 | Reinício do processo após trocar a chave ITAD (P3) | A) Investigar o que ainda guarda a chave antiga e invalidar só isso; remover `ProcessPhoenix` se for supérfluo<br>B) Manter o reinício | A, com investigação no passo 3.12 antes de mexer | ASY-003 |
| D9 | Tema (P4) | A) App só escuro: remover `LightColorScheme` e limitar as cores dinâmicas ao destaque<br>B) Suportar tema claro de verdade | A. Só existe tema escuro hoje e o design system (`#080B14`) é escuro | FRT-005 |
| D10 | Refresh automático da Minha Lista (P5) | A) Manter ao abrir, mas em lote e no máximo 1 vez por hora<br>B) Remover o automático e deixar só o pull-to-refresh | A | PRF-002 |
| D11 | Cookie de maioridade da Steam | **Decidido pelo usuário em 2026-12-23:** o padrão continua sem restrição de conteúdo adulto (cookie enviado), com uma opção em Configurações para desligar | Decidido | PRV-002 |
| D12 | Versão do app durante a revisão — **decidido: A** | A) Um `chore(release)` ao fim de cada onda concluída (v1.25.15, v1.25.16, ...)<br>B) Um único bump ao fim da revisão (v1.26.0) | A, porque o APK vai para o círculo pequeno em lotes | Todos |
| D13 | Política de commits | Um commit por passo, Conventional Commits em português, IDs no rodapé (`Refs: COR-001`), sem coautoria do Claude, sem push nem merge | Esta | Todos |

## 4. Ondas

Tipos de mudança: interna, comportamento interno, contrato público, dados persistidos, configuração e valores padrão, dependência e infraestrutura, concorrência/cache/async. A coluna Reversão é "Reverter o commit" quando não há observação. Migração só se reverte antes de publicar o APK: depois, a correção é uma nova migração.

### Onda 1 — Rede de segurança e app que não abre

| Passo | Apontamentos | Arquivos | Mudança | Tipo | Proteção contra regressão | Risco | Reversão |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 1.1 | TST-001 | `core/data/.../util/` (novo `LruCache` em Kotlin puro), `ProtonDbRepositoryImpl`, `SteamPlayersRepositoryImpl`, `TwitchRepositoryImpl` | Trocar `android.util.LruCache` por um LRU em Kotlin puro (`LinkedHashMap(accessOrder = true)` com `removeEldestEntry`, sincronizado) | Interna | Os 22 testes hoje vermelhos passam; teste novo do LRU (capacidade, ordem de acesso, concorrência) | Baixo | Reverter o commit |
| 1.2 | DVO-001 | `.github/workflows/ci.yml` | CI em `push` de todas as branches e em todo PR | Dependência e infraestrutura | O próprio CI roda na branch da revisão | Baixo | Reverter o commit |
| 1.3 | DVO-001 (manual) | Configurações do GitHub | Proteção de `master` exigindo o check "Build & Unit Tests" (`gh api`, com seu aval, ou pela interface) | Configuração | Verificar a regra com `gh api` depois | Médio | Remover a regra |
| 1.4 | TST-003 | `core/data/src/androidTest/.../MigrationTest.kt`, `build.gradle.kts` do `core:data` | `MigrationTestHelper`, um teste por salto de 9 em diante, um encadeado 9→21 e o específico de DAD-001; expor a lista de migrações para o teste. **Roda no aparelho, não aqui** | Interna (teste) | O teste de 2→3 falha antes do passo 1.5 e passa depois | Baixo | Reverter o commit |
| 1.5 | DAD-001 | `core/data/.../di/DatabaseModule.kt` | `MIGRATION_2_3` acrescenta os 6 `ALTER TABLE alert_log ADD COLUMN ... NOT NULL DEFAULT ...` no padrão da `MIGRATION_4_5`; conferir 1→2 e 3→4 contra as entidades dos commits `6d7243b` e `1fda4f1` | Dados persistidos | `MigrationTest` 2→3 (1.4); roteiro manual com banco v2 | Alto | Reverter o commit antes de distribuir |
| 1.6 | CNF-002 | `UserPreferencesDataStore`, `NotificationConfigDataStore`, `PriceAlertPreferences`, `MainActivity.kt:109`, `DealsViewModel.kt:72` | `ReplaceFileCorruptionHandler { emptyPreferences() }` nos 3 DataStores; `.catch { emit(false) }` no tema; `runCatching` no `valueOf` do `ViewMode`; escritas de preferência sem exceção solta | Comportamento interno | Teste com arquivo de DataStore corrompido: abre com os padrões | Baixo | Reverter o commit |
| 1.7 | SEG-002 | `SettingsViewModel`, `SaveApiKeyUseCase`, `ApiKeyRepositoryImpl`, `IgdbAuthInterceptor`, `ApiKeyInterceptor`, `GgDealsApiKeyInterceptor` | `trim()` e validação do conjunto de caracteres ao salvar, com erro no card; nos interceptors, `IllegalArgumentException` vira `IOException` | Comportamento interno | Teste de interceptor com chave contendo `\n` e caractere de controle: lança `IOException`, não derruba | Baixo | Reverter o commit |
| 1.8 | CNF-004 | `GameDetailViewModel.kt:321,330,378-381`, `GameRepositoryImpl.kt:169-178,224` | Proteger o `async` de `getGame` contra exceção fora do `try` (`supervisorScope` ou captura), sem engolir `CancellationException` | Concorrência, cache, async | Teste com `getGame` lançando `IllegalStateException`: a tela vai para erro | Médio | Reverter o commit |

**Pronto quando:** 101 testes verdes (as 22 falhas da linha de base resolvidas, sem falha nova); build, detekt e ktlint sem aviso novo; CI rodando na branch da revisão; `MigrationTest` entregue para você rodar no aparelho (roteiro: instalar o APK antigo com banco v2, atualizar, abrir).

### Onda 2 — O que o usuário vê errado hoje

| Passo | Apontamentos | Arquivos | Mudança | Tipo | Proteção contra regressão | Risco | Reversão |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 2.1 | FRT-001 | `feature/deals/.../DealsScreen.kt:52-56,94-99`, `NavGraph.kt:192` | `onNavigateToSettings` em `DealsScreen`, ligado à rota `settings/api-keys` | Comportamento interno | Roteiro manual (sem chave ITAD, tocar em "Configurar agora" abre a configuração) | Baixo | Reverter o commit |
| 2.2 | FRT-004 | `core/ui/.../ErrorState.kt`, novo `Throwable.toUserMessage()`, `DealsScreen.kt:131`, `HomeViewModel.kt:180`, `GameDetailViewModel.kt:380`, `MyListViewModel.kt:212`, `FreeGamesViewModel.kt:69,83` | Mapeador único em português: sem conexão, tempo esgotado, 401/403 (vira o estado "Revisar chave"), 429, genérico. Texto vai para `strings.xml` (Q11) | Comportamento interno | Testes do mapeador para `UnknownHostException`, `SocketTimeoutException`, `HttpException` 401/403/429/500 | Baixo | Reverter o commit |
| 2.3 | CNF-001 | `GameRepositoryImpl.kt:331-334`, `GameDetailViewModel.kt:330,351-361` | `getGame` sem cache e sem rede passa a falhar; o ViewModel trata `game == null` como erro e mostra o "Tentar novamente" que já existe | Comportamento interno | Teste do ViewModel com repositório falso sem cache e sem rede: estado `error`; com cache: sem mudança | Médio | Reverter o commit |
| 2.4 | TST-004 (parte 1) | `core/data/src/test/.../paging/` (novos) | Testes de caracterização de `DealsPagingSource` e `PopularDealsPagingSource` (chave empacotada, `MAX_EMPTY_PAGES`, `filterToStoreLeader`, keyshop, filtro de lojas) com serviços falsos. Os testes que codificam o bug ficam marcados para o passo que o corrige | Interna (teste) | Passam antes e depois, exceto o específico do bug de cada passo seguinte | Baixo | Reverter o commit |
| 2.5 | COR-001 | `DealsPagingSource.kt:182-193`, `PopularDealsPagingSource.kt:274-284` | `enrichWithKeyshop` usa `toKeyshopPrice()` (que filtra BRL) e exige `deal.currency == "BRL"` antes de substituir | Comportamento interno | Teste novo: GG.deals responde `USD` e o deal BRL sai intacto (falha antes) | Médio | Reverter o commit |
| 2.6 | COR-009 | `DealsPagingSource.kt:79-111` | `filterToStoreLeader` compara só preços da moeda do deal e passa `vouchers = true` | Comportamento interno | Teste novo com preços BRL e USD misturados | Médio | Reverter o commit |
| 2.7 | COR-008 | `PopularDealsPagingSource.kt:197-201`, `GameRepositoryImpl.kt:1314,1362` | Contador de páginas vazias como no `DealsPagingSource` (`MAX_EMPTY_PAGES`); corrigir o salto de offset da Home "Populares" | Comportamento interno | Teste: um lote vazio não encerra a paginação; offsets da Home contíguos | Médio | Reverter o commit |
| 2.8 | COR-010 | `core/data/.../util/StoreFilterUtil.kt:46,49,69` | Casar por token inteiro ou prefixo em vez de `contains("ea")`, `contains("epic")`, `contains("origin")` | Comportamento interno | Testes por nome de DRM e loja (inclui nomes que hoje casam por engano) | Médio | Reverter o commit |
| 2.9 | COR-006 | `ItadMapper.kt:89-98`, `GameRepositoryImpl.kt:1814-1823`, `PopularDealsPagingSource.kt:323-332`, `PriceAlertWorker.kt:284-291` | Um único `parseIsoInstant` (`OffsetDateTime.parse(...).toInstant()`, com fallback para sufixo Z e data pura) no lugar das 4 cópias; `Timber.w` quando cair no 0 | Comportamento interno | Testes com `2026-05-01T10:00:00+02:00`, `...Z`, data pura e lixo. **O efeito em Android 8–13 só se vê em emulador (roteiro)** | Médio | Reverter o commit |
| 2.10 | DAD-002 | `DealsViewModel` (ou o `Pager` em `GameRepositoryImpl`), `DealsScreen.kt:177,216` | Deduplicar por `gameId` com conjunto de IDs vistos, reiniciado a cada `Pager` | Comportamento interno | Teste com duas páginas com ID repetido: a lista não tem chave duplicada | Médio | Reverter o commit |
| 2.11 | COR-002 | `PriceAlertDialog.kt:61-68,163,249-251`, `CheckPriceAlertsUseCase.kt:37-40` | Slider de 5% a 100% com padrão de 50% (Q7); o use case trata `threshold <= 0` como "nunca dispara", defendendo os alertas já gravados com 0 | Comportamento interno | Teste do use case: PERCENTAGE com `threshold = 0` e `cut = 0` → vazio (falha antes) | Médio | Reverter o commit |
| 2.12 | COR-003 | `PriceAlertDialog.kt:174,253`, novo `BrlInputParser` | Parser testável: aceita `,` e `.`, no máximo um separador decimal e duas casas; valida `> 0`; erro visível no campo | Comportamento interno | Testes: "49,90" → 49.9; "49.90" → 49.9; "1.000,00" → 1000.0; "abc" e "4.9.9" → erro | Baixo | Reverter o commit |
| 2.13 | COR-012 (D7) | `CheckPriceAlertsUseCase.kt` | `MAX_PRICE` também dispara com `current == 0 && cut == 100`. **Só se D7 = A** | Comportamento interno | Teste novo: jogo a R$ 0 com `cut = 100` dispara; jogo a R$ 0 sem `cut` (dado ausente) não | Baixo | Reverter o commit |

**Pronto quando:** suíte completa sem falha nova; testes dos PagingSources, do mapeador de erros, do parser de preço e do use case de alerta no repositório; roteiro manual entregue (sem chave ITAD → botão; um jogo sem keyshop BR → sem "Keyshop" falso; salvar alerta com "49,90" e com slider padrão; jogo novo sem rede → "Tentar novamente").

### Onda 3 — Worker de alertas confiável

| Passo | Apontamentos | Arquivos | Mudança | Tipo | Proteção contra regressão | Risco | Reversão |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 3.1 | TST-006 | `GameRepositoryImpl.kt:1710-1713`, `PriceAlertWorker.kt:150,181`, `MyListViewModel.kt:321`, `MyListScreen.kt:405-409`, módulo Hilt | Injetar `java.time.Clock` e usá-lo nesses pontos; `Clock.fixed` nos testes | Comportamento interno | Testes existentes continuam verdes; hora real só no módulo Hilt | Baixo | Reverter o commit |
| 3.2 | TST-002 (parte 1) | `core/domain/src/test/.../CheckPriceAlertsUseCaseTest.kt` | Testes de caracterização do use case (percentual, preço máximo, filtro de lojas, keyshop, alerta global × por jogo) | Interna (teste) | Passam antes e depois | Baixo | Reverter o commit |
| 3.3 | ARQ-002 (parte 1), TST-002 (parte 2) | `core/notifications/.../PriceAlertWorker.kt`, novo `PriceAlertRunner` | Extrair do worker a lógica (fases 1, 2 e 3) para uma classe sem dependência de Android, com as mesmas dependências por interface. **Comportamento idêntico**; o worker só chama o runner. Testes de caracterização com DAOs e `ItadApiService` falsos | Interna | Testes de caracterização do runner passam antes e depois; roteiro manual do alerta | Alto | Reverter o commit |
| 3.4 | ASY-001, SOP-001 | `PriceAlertWorker.kt:102-111,338-341`, `PriceMonitorService.kt`, `MainActivity.kt:90-98`, `SettingsViewModel.kt:276-285`, `AndroidManifest.xml`, tela de Configurações | `setForeground` opcional (`runCatching`, aviso no log); remover o `PriceMonitorService`, o toggle e a permissão `FOREGROUND_SERVICE_DATA_SYNC` se mais nada a usa (Q2) | Comportamento interno | Teste do worker com `setForeground` lançando: processa mesmo assim; grep dos símbolos removidos vazio; roteiro manual (alerta com o app fechado) | Alto | Reverter o commit |
| 3.5 | CNF-003 (base) | novo helper `suspendRunCatching` em `core/domain` (ou `core/network`), `ApiKeyProviderImpl.kt:40-46` como modelo | Helper que relança `CancellationException`; usado primeiro no runner. A troca dos 174 `runCatching` restantes é gradual e continua na Onda 8 | Concorrência, cache, async | Teste do helper: cancela, propaga; erro comum vira `Result.failure` | Baixo | Reverter o commit |
| 3.6 | ASY-003 | `PriceAlertRunner`, `PriceAlertNotifier.kt` | Gravar o `alert_log` antes de notificar, em `withTransaction`; não gravar se `areNotificationsEnabled()` for falso (Q10) | Concorrência, cache, async | Teste: falha entre a gravação e a notificação não duplica; notificações negadas não gravam | Alto | Reverter o commit |
| 3.7 | ASY-002 | `PriceAlertRunner` | Contar os lotes que falharam na fase 1: se algum falhou e `runAttemptCount < N`, `Result.retry()`; no teto, `failure` com o motivo (não `success`). Fases 2 e 3 seguem tolerantes | Concorrência, cache, async | Teste com `ItadApiService` falso falhando em 1 de 3 lotes: retry; após o teto, failure | Alto | Reverter o commit |
| 3.8 | COR-004 | `PriceAlertRunner` (fases 1 e 2), `SavedGameDao.kt:55-60` | Snapshot sempre com `getPrices` sem `shops` e sem `deals` (Q8); o filtro de lojas do alerta só decide o disparo | Comportamento interno | Teste: alerta com `storeIds=[61]`, Steam R$ 50 e GOG R$ 30 → snapshot com as duas lojas; alerta avaliado só contra a Steam | Alto | Reverter o commit |
| 3.9 | COR-005 | `PriceAlertRunner`, `SavedGameEntity`, `SavedGameDao`, `DatabaseModule.kt` (migração 21→22), `core/data/schemas/` | Buscar `getKeyshopPricesBatch` (até 100 IDs) para os jogos com alerta, persistir o resultado com `keyshopUpdatedAt`, e ignorar keyshop com mais de 24h na comparação. **Migração 21→22** | Dados persistidos | `MigrationTest` 21→22; teste com keyshop gravado a R$ 40, GG.deals respondendo R$ 70 e alerta MAX_PRICE 50 → sem notificação | Alto | Reverter o commit antes de distribuir |
| 3.10 | COR-007 (Q3), DAD-005 | `PriceAlertRunner`, `AlertLogDao`, `DatabaseCleanup.kt:55`, `MyListRepositoryImpl.kt:108-110`, `SettingsViewModel.kt:346` | Dedup por ciclo agendado, com nova notificação se o preço cair abaixo de `alert_log.currentPrice`; `alert_log` fora do "Limpar cache" e do `onScheduleChanged`; `deleteGame` apaga `price_alerts` do jogo na mesma `@Transaction` | Comportamento interno + dados | Testes: atraso de 3h não suprime o ciclo seguinte; queda de preço renotifica; mesmo preço não repete; remover jogo apaga o alerta | Alto | Reverter o commit |
| 3.11 | DAD-004 | `DatabaseCleanup.kt:30-35`, `GameDao` | `deleteCachedBefore` ignora IDs presentes em `saved_games` (`... AND id NOT IN (SELECT gameId FROM saved_games)`) | Dados persistidos (consulta) | Teste do DAO: jogo salvo e antigo não é podado; jogo antigo não salvo é | Médio | Reverter o commit |
| 3.12 | ASY-003 (D8), P3 | `ProcessPhoenix.triggerRebirth` na troca da chave ITAD | Investigar o que ainda guarda a chave antiga (PagingSources? estado de ViewModel?) e invalidar só isso; remover o reinício se for supérfluo. **Só depois da investigação, com o relato a você** | Concorrência, cache, async | Roteiro manual: trocar a chave com o worker rodando e a aba Ofertas aberta | Médio | Reverter o commit |
| 3.13 | OBS-002, ASY-004 | `PriceAlertRunner`, novo `AlertRunStatus` em DataStore, `PriceAlertScheduler.kt:41-69`, `BootReceiver`, `DealHunterApp.kt:85-91`, Configurações > Notificações | Persistir `lastRunAt`, `lastSuccessfulRunAt`, resultado (OK, PARCIAL n/m, FALHOU com motivo), jogos verificados e alertas encontrados; mostrar na tela, com destaque se passar de 2× o intervalo; no `schedule()` (boot, atualização, abertura), se `now - lastSuccessfulRunAt` passar do período + tolerância, enfileirar o worker na hora (catch-up) | Concorrência, cache, async | Testes com `Clock.fixed`: catch-up dispara só quando atrasado; status gravado por resultado | Alto | Reverter o commit |

**Pronto quando:** suíte completa sem falha nova (inclui os testes novos do runner); roteiro manual entregue (criar alerta com limite alto → notificação; desligar a rede → status "PARCIAL/FALHOU" em Configurações; reiniciar o aparelho depois do horário → catch-up); a revisão da Onda 3 relatada a você, com os efeitos na migração 22.

### Onda 4 — Chaves de API e segurança

| Passo | Apontamentos | Arquivos | Mudança | Tipo | Proteção contra regressão | Risco | Reversão |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 4.1 | SEG-001 (D4) | `app/build.gradle.kts:51-64`, `.gitignore`, `docs/SETUP_DEV.md` | Build debug com a chave debug de cada máquina e `applicationIdSuffix = ".debug"`; `*.jks` e `*.p12` no `.gitignore`; corrigir a documentação. A rotação da chave de release fica com você (D4, B) | Configuração | `assembleDebug` e `assembleRelease` geram APKs com IDs diferentes; roteiro manual (instalar os dois no mesmo aparelho) | Médio | Reverter o commit |
| 4.2 | SEG-003 (Q5) | `ApiKeyRepositoryImpl.kt:26-40,61-83,95-108`, `SettingsViewModel.kt:189-233` | "Testar" valida a chave candidata sem tocar no armazenamento (parâmetro explícito na requisição de teste); salvar só no "Salvar"; distinguir 401/403 ("inválida") de `IOException` ("não foi possível validar") | Comportamento interno | Testes: cancelar o teste não altera a chave salva; resposta 401 × falha de rede | Médio | Reverter o commit |
| 4.3 | SEG-004 (D5) | `ApiKeyDataStore.kt:132-137,154-167` | Apagar só em corrupção real (`AEADBadTagException`, `InvalidProtocolBufferException`, `GeneralSecurityException` de keyset) e tentar de novo em erro transitório; sem fallback em texto puro (chaves em memória com aviso na UI). Migrar e apagar o `_plain` existente quando o armazenamento cifrado voltar | Dados persistidos | Testes do recuperador com falhas simuladas de cada tipo | Alto | Reverter o commit |
| 4.4 | SEG-008 | `ApiKeyCard.kt:106-128`, `IgdbCredentialsCard.kt:127,150`, `SettingsScreen` | `KeyboardType.Password` com autocorreção desligada; `FLAG_SECURE` na tela de configurações | Comportamento interno | Roteiro manual (captura de tela bloqueada nesta tela; teclado sem sugestão) | Baixo | Reverter o commit |
| 4.5 | SEG-005 | `core/ui/.../util/UriUtil.kt`, `GameDetailScreen.kt:816,2028,2160`, `FreeGamesScreen.kt:57,152` | `openUriSafe` aceita só `https` (e `http` se preciso); usado por todas as telas | Comportamento interno | Testes da validação: `https` ok; `javascript:`, `intent:` e `file:` rejeitados | Baixo | Reverter o commit |
| 4.6 | SEG-006 | `PriceAlertNotifier.kt:74-81`, `app/src/main/res/xml/shortcuts.xml` | `.setPackage(context.packageName)` no PendingIntent; `targetPackage` e `targetClass` nos atalhos | Comportamento interno | Roteiro manual (tocar na notificação e nos atalhos abre o app) | Baixo | Reverter o commit |
| 4.7 | SEG-007, CNF-005 | `file_paths.xml`, `CrashReporter.kt:39,53-69` | Gravar em `files/diagnostics/crash_log.txt` com `path="diagnostics/"`; truncar com `takeLast` e gravar com `AtomicFile` | Comportamento interno | Testes: o crash mais recente sobrevive ao limite; arquivo temporário não vira o definitivo | Baixo | Reverter o commit |
| 4.8 | PRV-002 (D11) | `NetworkModule.kt:260-269`, `UserPreferencesDataStore`, Configurações | Nova preferência "Permitir conteúdo adulto", **ligada por padrão** (comportamento atual preservado); o interceptor da Steam Store só envia o cookie `birthtime`/`wants_mature_content` enquanto ela estiver ligada. Documentar o cookie como risco aceito em `PRIVACIDADE.md` | Configuração e valores padrão | Teste do interceptor com a opção ligada e desligada; padrão ligado confere com o comportamento da linha de base; roteiro manual (desligar e abrir um jogo com restrição de idade) | Baixo | Reverter o commit |
| 4.9 | DVO-003 | `.github/workflows/ci.yml` | `permissions: contents: read`, ações fixadas por SHA, job de `gitleaks`, parar de publicar o APK debug como artefato | Dependência e infraestrutura | O CI continua verde na branch | Médio | Reverter o commit |
| 4.10 | PRV-001 | `docs/privacidade/PRIVACIDADE.md`, `docs/seguranca/SEGURANCA.md` | Reescrever as tabelas "Dados compartilhados" e "Armazenamento local" a partir de `NetworkModule.kt` e do worker; declarar as fontes não oficiais como risco aceito (Q13) | Interna (documentação) | Revisão por você | Baixo | Reverter o commit |

**Pronto quando:** suíte completa sem falha nova; roteiro manual entregue (debug e release coexistem; "Testar" e cancelar mantém a chave anterior; chave IGDB colada com espaço é aceita após `trim`); lista do que depende de você (rotação da chave de release, se a keystore circulou).

### Onda 5 — Regras de preço no domínio (maior risco)

| Passo | Apontamentos | Arquivos | Mudança | Tipo | Proteção contra regressão | Risco | Reversão |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 5.1 | TST-004 (parte 2) | `core/data/src/test/.../GameRepositoryImplTest` e golden masters (novos) | Capturar as saídas atuais de melhor oferta, HOT/ATL, keyshop e desconto para entradas representativas (jogo sem desconto, com desconto, no mínimo histórico, grátis, keyshop em BRL e em USD) e fixá-las | Interna (teste) | Passam antes e depois, exceto as diferenças declaradas dos passos 5.3 a 5.5 | Baixo | Reverter o commit |
| 5.2 | QLD-001 (parte 1) | `core/domain/.../pricing/` (novo) | Funções puras `resolveBestOffer`, selos HOT/ATL e `isCheapestInCurrency` em `core:domain`, com o comportamento da regra única (Q6) e **sem ligar a ninguém ainda** | Interna | Testes unitários das funções | Baixo | Reverter o commit |
| 5.3 | COR-011 | `core/domain/.../pricing/`, pontos que hoje calculam `Int(…)` e `roundToInt()` | `discountPercent(current, regular)` com regra única (`floor` sobre centavos, como o `cut` da ITAD) | Comportamento interno | Testes: 49,99/99,99 = 50%, não 49% nem 51% | Médio | Reverter o commit |
| 5.4 | QLD-001 (parte 2) | Home, Deals, Em alta, Detalhe, Minha Lista, worker (um subpasso por cópia: 5.4a a 5.4f) | Trocar cada cópia das regras pelas funções do domínio, **uma por commit**, com o golden master do passo 5.1 passando em cada subpasso | Comportamento interno | Golden master + testes dos PagingSources + roteiro manual (selos iguais na Minha Lista e no detalhe) | Alto | Reverter o commit |
| 5.5 | QLD-008 | novo `KeyshopStore { ID; LABEL }`, `ItadFlag`, campo `source` em `Deal`, ~7 arquivos | Eliminar as 3 sentinelas de keyshop e os literais `"H"`/`"N"`/`"S"` | Interna | Golden master + testes dos PagingSources | Médio | Reverter o commit |
| 5.6 | QLD-009 | `ItadMapper.kt:34-47`, `GameRepositoryImpl.kt:365-379,398-410` | `ItadMapper.toPriceList` como mapeador único; filtro de loja e moeda depois | Comportamento interno | Golden master de `getGamePrices` e `getGamePricesBatch` | Médio | Reverter o commit |
| 5.7 | DAD-003 | `ItadCommonDto.kt:8-10`, `ItadDealItemDto`, `ItadMapper.kt:27`, `PriceFormatter.kt:12`, `MyListRepositoryImpl.kt:141`, `BestOfferResolver.kt:23` | `amount: Double?` sem default, descartando a entrada quando for nulo; "Grátis" só com `amount == 0 && cut == 100` | Contrato (interno de parsing) | Testes de parse: preço ausente não vira "GRÁTIS" nem melhor oferta | Alto | Reverter o commit |
| 5.8 | QLD-002 | novo `DealEnricher` em `core:data`, `DealsPagingSource`, `PopularDealsPagingSource`, `GameRepositoryImpl` | Um enriquecedor injetável (keyshop com guarda de moeda e deslistados, capas, ATL) usado pelos três; montagem de `Deal` só via `ItadMapper`; dependências obrigatórias | Comportamento interno | Testes de caracterização do passo 2.4 e o golden master passando | Alto | Reverter o commit |
| 5.9 | ARQ-002 (parte 2) | `PriceAlertRunner`, `MyListRepository`, `GameRepository` | O runner usa `MyListRepository` (com `savePriceSnapshotsBatch`) e `GameRepository.getGamePricesBatch`; um único serializador `@Serializable PriceJson`; o worker deixa de importar DAOs e entidades | Comportamento interno | Testes de caracterização do runner (3.3) | Alto | Reverter o commit |
| 5.10 | ARQ-001 | interfaces em `core:domain` para `UserPreferencesDataStore`, `PriceAlertPreferences` e o agendador; bindings no Hilt; módulos de feature | As features param de importar classes concretas de `core:data` e `core:notifications` | Comportamento interno | Build das 12 features; testes existentes | Alto | Reverter o commit |
| 5.11 | ARQ-003 (parcial), LNG-001 | use cases `GetBestOfferUseCase`, `RefreshSavedGamePricesUseCase`, `SortSavedGamesUseCase`; `DescriptionParser.kt`; `GameDetailViewModel.kt` | Criar os 4 use cases da mitigação, remover os use cases de repasse, mover o parser para arquivo próprio e o HTML→texto para `core:data` | Comportamento interno | Testes do parser e dos use cases novos | Médio | Reverter o commit |

**Pronto quando:** suíte completa sem falha nova; golden master sem diferença além das declaradas (`COR-011` e `COR-001`); roteiro manual de selos, descontos e melhor oferta nas telas Home, Ofertas, Detalhe e Minha Lista, mostrando o mesmo valor para o mesmo jogo.

### Onda 6 — Desempenho, mídia e rede

| Passo | Apontamentos | Arquivos | Mudança | Tipo | Proteção contra regressão | Risco | Reversão |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 6.1 | PRF-001, FRT-003 (D3) | `GameDetailScreen.kt:375-379,1414-1455,1552-1588`, `MediaViewerScreen.kt:300-319` | Poster com play; um player compartilhado e pausado em `ON_STOP`; `setAudioAttributes(USAGE_MEDIA, handleAudioFocus = true)` e `setHandleAudioBecomingNoisy(true)` no MediaViewer | Comportamento interno | Roteiro manual (jogo com muitos vídeos: só 1 codec ativo; app em background: o áudio para) | Médio | Reverter o commit |
| 6.2 | PRF-002 (D10) | `MyListViewModel.kt:120-144,205-231,337-367`, `MyListRepositoryImpl.kt:27,116-147`, `GameRepository` | `getAllTimeLowBatch` em blocos de 50; gravações em lote com `@Transaction`; `.flowOn(Dispatchers.Default)`; `gameDao.getByIds`; refresh automático no máximo 1 vez por hora | Concorrência, cache, async | Testes de ViewModel com repositório falso (chamadas = `ceil(N/50)`); roteiro manual com 50+ jogos | Alto | Reverter o commit |
| 6.3 | PRF-003 | `GameRepositoryImpl.kt:1555-1570,1641-1646,1763-1786`, `PriceAlertWorker.kt:128` | `gameDao.getByIds(ids)` uma vez; projeção leve `id, steamAppId, coverUrl, publisher`; `getGameInfo` em paralelo com limite | Concorrência, cache, async | Golden master (5.1) | Médio | Reverter o commit |
| 6.4 | PRF-004 | `GameRepositoryImpl.kt:183-225,476,706,817,982,1121` | Memoizar `getAppDetails(appId, language)` por alguns minutos; marcar `steamEnrichedAt` para não repetir em cache hit antes do TTL | Concorrência, cache, async | Teste: uma abertura gera uma só chamada de `appdetails` | Médio | Reverter o commit |
| 6.5 | PRF-005 | `GameCard.kt:62`, `AchievementsBottomSheet.kt:238`, `HeroCarousel.kt:128` | `AsyncImage` com `placeholder` e `error` no lugar de `SubcomposeAsyncImage` | Interna | Roteiro manual (rolar Ofertas e Conquistas) | Baixo | Reverter o commit |
| 6.6 | PRF-006 | `DealsPagingSource.kt:251-309` | Disparar o `getPrices` em `async` junto com o ATL | Concorrência, cache, async | Testes de caracterização (2.4) | Médio | Reverter o commit |
| 6.7 | RED-001 | `RateLimitInterceptor.kt:28-50`, `NetworkModule.kt:48,65` | Limitar a espera ao orçamento restante (até 2 retries de 1 a 4 s); devolver o 429 na hora se `Retry-After` passar do orçamento; checar `call().isCanceled()` | Concorrência, cache, async | Teste do interceptor com `MockWebServer`: `Retry-After: 60` volta em menos de 1 s | Alto | Reverter o commit |
| 6.8 | RED-002 | `NetworkModule.kt:97-351`, `DealHunterApp.kt:56-72` | Um `OkHttpClient` base `@Singleton`; os específicos derivados por `newBuilder()`; o Coil usa o mesmo cliente | Dependência e infraestrutura | Testes de rede existentes; roteiro manual (Home, Detalhe, trailer, imagens) | Alto | Reverter o commit |
| 6.9 | RED-003, CNC-001 | `HltbEndpointResolver.kt`, `HltbRepositoryImpl.kt:84-111` | Limite de bytes e de chunks, `withTimeout` global caindo no fallback; não guardar em cache o fallback vindo de falha; invalidar também em 404 | Concorrência, cache, async | Testes do resolvedor com resposta enorme e com falha | Médio | Reverter o commit |
| 6.10 | CNC-002 (D6) | `IgdbTokenAuthenticator.kt:116-160`, Configurações | Perdedores do CAS aguardam o refresh (5 s) e repetem; conforme D6, a UI pede o Client Secret ou o authenticator sai | Concorrência, cache, async | Teste com 2 requisições simultâneas e token vencido | Alto | Reverter o commit |

**Pronto quando:** suíte completa sem falha nova; roteiro manual de vídeo, refresh da Minha Lista com 50 jogos, aba Ofertas e Detalhe; sem medição de desempenho por falta de aparelho (fica no roteiro: `dumpsys media.codec`, tempo do refresh).

### Onda 7 — Acessibilidade, UX e dados do usuário

| Passo | Apontamentos | Arquivos | Mudança | Tipo | Proteção contra regressão | Risco | Reversão |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 7.1 | FRT-002 | `GameDetailScreen.kt`, `MyListScreen.kt` e telas com imagem clicável | Rótulos, `onClickLabel`, `role`, `stateDescription`, `onLongClickLabel` **e** botão visível de alerta no card; `heading()` nos títulos | Comportamento interno | Roteiro manual com TalkBack | Baixo | Reverter o commit |
| 7.2 | FRT-005 (D9) | `core/ui/theme/Color.kt`, `Theme.kt` | `TextSecondary` com α ≥ 0,55 (5,4:1) e `onSurfaceVariant` sem alpha; proibir `copy(alpha < 0.55f)` em `Text`; remover `LightColorScheme` | Configuração e valores padrão | Teste que valida o contraste dos tokens (cálculo WCAG); roteiro visual | Médio | Reverter o commit |
| 7.3 | FRT-006 | `HeroCarousel.kt:64-69` | Não avançar com leitor de tela ativo nem durante a interação; `animateScrollToPage` protegido | Comportamento interno | Roteiro manual | Baixo | Reverter o commit |
| 7.4 | FRT-007 | `MyListScreen.kt:444-450`, `GameDetailScreen.kt:2027-2029,2060-2062`, `CouponsSection.kt:191` | Remover o `.size(<48.dp)` do `IconButton` e reduzir só o `Icon` | Comportamento interno | Roteiro manual | Baixo | Reverter o commit |
| 7.5 | FRT-008 | Strings novas e `contentDescription` desta revisão | Só a regra "string nova vai para `strings.xml`" e os `contentDescription` dos passos 7.1 e 7.4. A migração das 153 strings existentes fica fora do plano | Interna | Build | Baixo | Reverter o commit |
| 7.6 | QLD-006 | `SettingsScreen.kt:741`, `SettingsViewModel.kt`, `CLAUDE.md` (checklist) | Ler a versão em runtime com `packageManager.getPackageInfo`; remover o item do checklist | Interna | Roteiro manual | Baixo | Reverter o commit |
| 7.7 | FRT-009 | `AndroidManifest.xml:58-106`, `NavGraph.kt:24,42,181` | Declarar também `android:scheme="dealhunter"`, mantendo `dealHunter`; completar os intent-filters de `home` e `events` | Contrato público (aditivo) | Roteiro com `adb shell am start -a android.intent.action.VIEW -d "dealhunter://game/..."` | Médio | Reverter o commit |
| 7.8 | OPS-001 (D1), parte 1 | `data_extraction_rules.xml:10-12,18-20`, `backup_rules.xml` | Tirar `dealhunter.db` das exclusões de `device-transfer` | Dados persistidos (configuração de backup) | Roteiro com `adb shell bmgr` | Médio | Reverter o commit |
| 7.9 | OPS-001 (D1), parte 2 | novas telas e use cases em `feature/settings`, `core/domain` | Exportar e importar Minha Lista, alvos de preço e alertas em arquivo JSON versionado pelo seletor de arquivos; importação valida o esquema e não apaga o que já existe sem confirmação. **Só se D1 = A ou C** | Contrato público (novo arquivo) | Testes de ida e volta (exportar → importar → igual); testes do arquivo inválido | Alto | Reverter o commit |

**Pronto quando:** suíte completa sem falha nova; roteiro manual de TalkBack, contraste e alvos de toque; teste de ida e volta do arquivo de exportação.

### Onda 8 — Limpeza, testes, observabilidade e documentação

| Passo | Apontamentos | Arquivos | Mudança | Tipo | Proteção contra regressão | Risco | Reversão |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 8.1 | QLD-005 | `feature/wishlist`, `feature/collection`, `feature/stores`, 5 componentes da Home, 5 métodos sem chamador de `GameRepository`, 4 tabelas, preferências e config de e-mail/WhatsApp sem uso, dependências (`android-mail`, `android-activation`, `coil-gif`, `lottie-compose`, `ksp` em `core:ui`, itens do catálogo), `proguard-rules.pro:75-79`, migração 22→23 com `DROP TABLE` | Remover o código morto, **um commit por camada** (UI, domínio, dados, dependências, e por último a migração) | Dados persistidos + interna | Build e testes verdes após cada commit; grep de cada símbolo vazio; `MigrationTest` 22→23; APK menor | Alto | Reverter os commits da UI e do domínio; a migração só avança |
| 8.2 | OBS-001, OBS-003 (D2) | `DealHunterApp.kt:77-80`, `CrashReporter.kt:26-27,83-98`, "Compartilhar diagnóstico" | Buffer circular de logs W/E (sem chaves nos argumentos), `getHistoricalProcessExitReasons()` no próximo start, rota atual e horário `ISO_OFFSET_DATE_TIME` no log de crash | Comportamento interno | Testes do buffer (rotação, sem chaves); roteiro com um 401 forçado | Médio | Reverter o commit |
| 8.3 | CNF-003 (restante) | 174 `runCatching` e 54 `catch (Exception)` em caminhos `suspend` | Trocar por `suspendRunCatching` nos caminhos que suspendem, em lotes por módulo; atualizar a seção "Error Handling Patterns" do `CLAUDE.md` | Concorrência, cache, async | Suíte completa a cada lote; teste de cancelamento nos pontos citados no relatório | Médio | Reverter o commit do lote |
| 8.4 | QLD-007 | `config/detekt/detekt.yml:18-20,28-32,38-39,54-56,83-86`, baselines | Reativar `TooGenericExceptionCaught` e `SwallowedException` (com lista de exceções), `UnusedPrivateMember` sem ignorar `@Composable`, e reduzir os baselines **sem regenerar** (só remover o que for corrigido) | Configuração | detekt sem item novo em relação à linha de base | Médio | Reverter o commit |
| 8.5 | TST-005 (parcial) | `MyListViewModel`, `HomeViewModel`, `docs/operacao/TESTES.md`, `build.gradle.kts` das features | Testes de ViewModel com `kotlinx-coroutines-test`, Turbine e fakes dos passos 5.10; atualizar `TESTES.md`; remover o Jupiter se não for adotado | Interna (teste) | Os próprios testes | Baixo | Reverter o commit |
| 8.6 | LNG-002 | `UserPreferencesDataStore.kt:80+`, `DealsViewModel.kt:73`, `MyListViewModel.kt:61`, `GameDetailViewModel.kt:543-544`, `DealsPagingSource.kt:111,152,203` | `Flow<ViewMode>` com parse seguro; `PRICE_STALE_THRESHOLD = 24.hours` compartilhado; constantes nomeadas no lugar de `* 1.01` | Interna | Testes existentes | Baixo | Reverter o commit |
| 8.7 | DVO-002 | `.github/dependabot.yml` (novo) | Dependabot para `gradle` e `github-actions`, semanal. **As atualizações em si ficam fora deste plano** (um PR por dependência, a seu critério) | Dependência e infraestrutura | CI verde | Baixo | Reverter o commit |
| 8.8 | DOC-001, DOC-002 | `docs/`, `CLAUDE.md`, `docs/adr/` (novo) | Versionar o `CLAUDE.md` (ou mover o conteúdo para `docs/arquitetura`), corrigir as divergências, atualizar ARQUITETURA, BANCO_DE_DADOS e TESTES; ADRs curtos para as 4 ou 5 decisões estruturais, incluindo as desta revisão; item "docs atualizadas" no template de PR | Interna (documentação) | Revisão por você | Baixo | Reverter o commit |
| 8.9 | PRC-001 (manual) | repositório | Integrar `fix/crashes` e esta branch em `master` por PR (com o CI verde); tags retroativas a partir dos commits `chore(release)`; tag e GitHub Release a cada versão. **Você faz ou me autoriza explicitamente** | Configuração | CI verde; revisão do PR por você | Médio | — |

**Pronto quando:** suíte completa sem falha nova; detekt e ktlint sem aviso novo; APK menor; `relatorio-mudancas.md` escrito (Fase 6).

## 5. Fora deste plano

Proposto por esforço, risco ou valor. Você pode trazer qualquer um de volta para uma onda.

| ID | Decisão proposta | Justificativa |
| --- | --- | --- |
| QLD-003 | Adiado | `GameRepositoryImpl` com 1955 linhas é esforço G. Fica pequeno depois das Ondas 5 e 6 (o enriquecedor, a memoização e os use cases já saem de lá); reavaliar então |
| QLD-004 | Adiado | `GameDetailScreen.kt` com 2495 linhas é esforço M a G e alto risco visual sem teste de UI. O parser sai na 5.11; o restante depende de testes de UI (TST-005) |
| ARQ-003 | Parcial | Só os 4 use cases da mitigação (5.11); o resto fica |
| ARQ-004 | Adiado | Baixa; `core:domain` virar módulo JVM depende de ARQ-001 e de mover `UiState`; sem impacto no usuário |
| TST-005 | Parcial | Só `MyListViewModel` e `HomeViewModel` (8.5); `GameDetailViewModel` e testes de UI Compose ficam |
| FRT-008 | Parcial | Só a regra para strings novas e os `contentDescription` (7.5); as 153 strings existentes ficam (Q11: o app é só pt-BR) |
| SEG-009 | Adiado (se D5 = A) | Migrar do `security-crypto` alfa para Keystore/Tink fica para uma revisão própria, com migração de dados |
| PRF-007 | Adiado | Baseline Profile e Macrobenchmark exigem aparelho para medir |
| DVO-002 | Parcial | Só o Dependabot (8.7); as atualizações de versão não entram aqui |

## 6. Critérios de conclusão

- Ao fim de cada onda, build, suíte completa e linters sem falha ou aviso novo em relação à linha de base (101 testes; as 22 falhas preexistentes ficam corrigidas na Onda 1).
- Fluxos críticos verificados automaticamente quando há teste, ou com roteiro manual entregue a você quando dependem de aparelho. Nenhum será dado como verificado sem isso.
- Todos os apontamentos do plano com status Corrigido, Parcial (com motivo) ou Bloqueado (com motivo).
- `execucao.md` atualizado a cada passo, e `relatorio-mudancas.md` ao fim.
- Sem push, merge, `push --force` nem acesso a ambientes reais sem pedido explícito seu. Os passos marcados "(manual)" ficam com você ou dependem de um pedido explícito.
