# Registro de execução — GameHunter (geral)

- **Status:** Em execução contínua (o usuário pediu para concluir todas as ondas antes de testar); Ondas 1 a 3 concluídas
- **Branch:** `revisao/2026-12-17-geral` (criada a partir de `fix/crashes`)
- **Commit de base:** `e959680` (só adiciona `docs/revisao/`; o código é idêntico ao de `9b62237`, v1.25.14)
- **Política combinada:** um commit por passo, Conventional Commits em português, IDs no rodapé (`Refs:`), sem coautoria do Claude; parar ao fim de cada onda; sem push nem merge. Aprovadas as ondas 1 a 3 em 2026-12-23; em seguida o usuário pediu para executar todas as ondas pendentes sem parar entre elas e testar tudo no final (isso vale como liberação das ondas 4 a 8). Um `chore(release)` ao fim de cada onda concluída (D12).

## Linha de base (antes da primeira mudança)

| Verificação | Comando | Resultado |
| --- | --- | --- |
| Build | `./gradlew assembleDebug` | OK |
| Testes | `./gradlew testDebugUnitTest --continue` | 101 testes: 79 passam, 22 falham (todos em `core:data`) |
| Linters | `./gradlew detekt ktlintCheck` | OK (detekt com 84 itens em baselines; ktlint sem problemas) |

Comando completo: `./gradlew testDebugUnitTest detekt ktlintCheck assembleDebug --continue` (log da execução em 2026-12-23 igual ao de 2026-12-17).

- **Testes que já falhavam (22):** `ProtonDbRepositoryImplTest` (7), `SteamPlayersRepositoryImplTest` (7), `TwitchRepositoryImplTest` (8), todos por `Method get in android.util.LruCache not mocked`. Corrigidos no passo 1.1.
- **Testes instáveis:** nenhum identificado.
- **Limitações:** sem aparelho nem emulador neste ambiente; testes instrumentados (`androidTest`), FGS, TalkBack, vídeo e Android 8–13 só podem ser verificados pelo usuário com roteiro.

## Decisões do usuário nesta execução

| Decisão | Resposta | Data |
| --- | --- | --- |
| Escopo aprovado | Ondas 1 a 3 | 2026-12-23 |
| D1 Backup | Exportar/importar JSON (Onda 7) | 2026-12-23 |
| D3 Vídeos | Poster com play (Onda 6) | 2026-12-23 |
| D4 Keystore | Só do usuário; sem rotação | 2026-12-23 |
| D7 Jogo grátis | Dispara com `cut = 100` (COR-012) | 2026-12-23 |
| D11 Conteúdo adulto | Padrão sem restrição; opção para desligar | 2026-12-23 |
| D12 Versão | Um bump por onda | 2026-12-23 |
| D2, D5, D6, D8, D9, D10, D13 | Recomendação do plano (premissa) | 2026-12-23 |

## Passos

| Data | Passo | Apontamentos | Commit | Alcance (usos afetados) | Arquivos alterados | Testes executados | Resultado | Impacto (nota curta) |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 2026-12-23 | 1.1 | TST-001 | `80d00c6` | `ProtonDbRepositoryImpl`, `SteamPlayersRepositoryImpl`, `TwitchRepositoryImpl` (únicos usos de `android.util.LruCache`; só `get` e `put`) | `core/data/.../util/LruCache.kt` (novo), 3 repositórios, `LruCacheTest` (novo) | `:core:data:testDebugUnitTest` — 60 ok; suíte completa 108 ok | Corrigido | As 22 falhas da linha de base passam; LRU sincronizado, sem dependência Android |
| 2026-12-23 | 1.2 | DVO-001 | `6046c31` | Só o gatilho do workflow; o upload do APK debug continua só em push para `master` | `.github/workflows/ci.yml` | YAML validado; o CI só prova no GitHub, no primeiro push | Corrigido (a validar no push) | CI passa a rodar em push de qualquer branch e em todo PR |
| 2026-12-23 | 1.3 | DVO-001 | — | Configuração do GitHub | — | — | **Pendente (manual)** | Proteção de `master` exigindo o check "Build & Unit Tests". Altera configuração externa: não executei sem pedido seu |
| 2026-12-23 | 1.4 | TST-003 | `c67b4cc` | `DatabaseModule` (lista de migrações vira `internal ALL_MIGRATIONS`, mesmo comportamento) | `DatabaseModule.kt`, `MigrationChainTest` (novo), `libs.versions.toml`, `core/data/build.gradle.kts` | `MigrationChainTest` 2 ok; mutação de controle (coluna `steamText` com tipo errado na 16→17) fez o teste falhar | Corrigido, **com ajuste do plano** | Cadeia 9→mais recente testada na JVM com `sqlite-jdbc` (dependência só de teste), em vez de `androidTest` que eu não conseguiria rodar aqui. O `androidTest` do plano **não** foi criado |
| 2026-12-23 | 1.5 | DAD-001 | `3a8d5d0` | Só `MIGRATION_2_3`; afeta quem tem banco v1/v2 (hoje trava) | `DatabaseModule.kt`, `MigrationChainTest` | Teste novo falhou antes da correção e passa depois; suíte completa 111 ok | Corrigido | Quem atualiza de v1/v2 deixa de travar e mantém as linhas de `alert_log` |
| 2026-12-23 | 1.6 | CNF-002 | `552024b` | 3 DataStores; coleta de cores dinâmicas no `MainActivity`; `DealsViewModel` | `PreferencesCorruption.kt` (novo), 3 DataStores, `MainActivity.kt`, `ViewMode.kt`, `DealsViewModel.kt`, 2 testes novos | `PreferencesCorruptionTest` 3 ok (inclui controle sem handler lançando `CorruptionException`); `ViewModeTest` 2 ok | Corrigido | Arquivo de preferências corrompido volta aos padrões em vez de travar o app. Escritas sem tratamento (`launchSafe`) ficaram de fora: ver Ocorrências |
| 2026-12-23 | 1.7 | SEG-002 | `b2a52d6` | `IgdbAuthInterceptor`, `ApiKeyRepositoryImpl` (todas as chaves), `SettingsViewModel`; ITAD e GG.deals usam query param (já codificado) | `ApiCredentials.kt` (novo), interceptor, repositório, `SettingsViewModel.kt`, 3 testes novos, `core/network/build.gradle.kts` (mockk) | `ApiCredentialsTest` 5, `IgdbAuthInterceptorTest` 4, `ApiKeyRepositoryImplTest` 5; sem a guarda, o interceptor lança `IllegalArgumentException` (mutação de controle) | Corrigido | Chave colada com espaço ou quebra de linha é gravada limpa; caractere inválido vira "inválida" no card; nunca mais derruba o app |
| 2026-12-23 | 1.8 | CNF-004 | `c9202f3` | `GameDetailViewModel.loadAll`; `getGame` do repositório não foi alterado | `GameDetailViewModel.kt`, `GameDetailViewModelTest` (novo), `feature/game-detail/build.gradle.kts` | `GameDetailViewModelTest` 2 ok; falhava antes com `IllegalStateException` não tratada | Corrigido | Exceção em `getGame` vira estado de erro (com "Tentar novamente") em vez de queda |
| 2026-12-23 | — | — | `103d6f8`, `612593e` | Versão e documentação | `app/build.gradle.kts`, `SettingsScreen.kt`, `docs/CHANGELOG.md` | Suíte completa | Concluído | Bump para 1.25.15 (versionCode 40), conforme D12 |
| 2026-12-23 | 2.1 | FRT-001 | `456629a` | `DealsScreen` (parâmetro novo com padrão), `NavGraph`; baseline do detekt de `feature/deals` atualizado com a nova assinatura | `DealsScreen.kt`, `NavGraph.kt`, `feature/deals/detekt-baseline.xml` | Compilação, detekt, ktlint; fluxo de tela é manual | Corrigido | "Configurar agora" abre Configurações em vez de não fazer nada |
| 2026-12-23 | 2.2 | FRT-004 | `421d76c` | Home, Deals, Detalhe, Minha Lista e Jogos Grátis (todos os pontos que expunham `e.message`) | `UserMessage.kt` (novo, `core/network`), `UserMessageTest` (novo, 8 testes), 5 telas/ViewModels | `UserMessageTest` 8 ok | Corrigido, **com desvio de Q11** | O texto em português fica no mapeador `Throwable.toUserMessage()`, e não em `strings.xml`, porque os ViewModels guardam `String` no estado e não têm `Context` |
| 2026-12-23 | 2.3 | CNF-001 | `73c425b` | `getGame` (único chamador: `GameDetailViewModel`); com cache o comportamento não muda | `GameRepositoryImpl.kt`, `GameRepository.kt` (KDoc), `GameRepositoryImplTest` (novo), teste do passo 1.8 | 3 testes novos; o de "sem cache e sem rede" falhava antes | Corrigido | Sem cache e sem rede, o detalhe mostra erro com "Tentar novamente" em vez de ficar vazio. O texto esperado no teste do 1.8 mudou de `"falha inesperada"` para a mensagem amigável do 2.2 (efeito do próprio 2.2, não alteração de regra) |
| 2026-12-23 | 2.4 | TST-004 | `5f880d4` | Só testes | `DealsPagingSourceTest` (novo) | 9 testes de caracterização, todos passam antes de mexer no código | Corrigido | Rede de proteção do feed de Deals |
| 2026-12-23 | 2.5 | COR-001 | `bfe87be` | `DealsPagingSource` e `PopularDealsPagingSource` (`enrichWithKeyshop`) | os 2 PagingSources, testes | Teste "keyshop em dólar" falhava antes; novo `PopularDealsPagingSourceTest` | Corrigido | Preço keyshop só vale se a moeda for a da oferta; some o "Keyshop" falso |
| 2026-12-23 | 2.6 | COR-009 | `6ed3607` | `filterToStoreLeader` (só no filtro por loja de Deals) | `DealsPagingSource.kt`, testes | Teste "ignora preços em outra moeda" falhava antes; teste novo de `vouchers = true` | Corrigido | Preços de outra moeda não entram na comparação; consulta passa a pedir cupons |
| 2026-12-23 | 2.7 | COR-008 | `127f9b4` | `PopularDealsPagingSource` e `getPopularDeals` (único chamador: Home) | os 2 arquivos, `GameRepositoryImplTest`, `PopularDealsPagingSourceTest` | 3 testes do PagingSource e 1 da Home falhavam antes (mutação de controle confirmou o da Home) | Corrigido, **com efeito visível** | Aceita até 8 lotes vazios antes de encerrar. `getPopularDeals` não corta mais o lote em `limit`: a primeira carga da Home "Populares" pode trazer mais de 10 jogos (vem com os deals do lote inteiro) |
| 2026-12-23 | 2.8 | COR-010 | `6279cb8` | `isShopAllowed`, `isStoreNameAllowed` (todos os filtros de loja e o worker) | `StoreFilterUtil.kt`, `StoreMatchingTest` (novo) | 4 testes de falso positivo falhavam antes; 2 de nomes conhecidos passavam antes e depois | Corrigido | Casamento por palavra inteira: Beamdog, Headup, Battlestate e "Original…" deixam de ser tratados como EA/Battle.net |
| 2026-12-23 | 2.9 | COR-006 | `7c3bc91` | 4 cópias de `parseTimestamp` (ItadMapper, GameRepositoryImpl, PopularDealsPagingSource, PriceAlertWorker) | `IsoInstant.kt` (novo), `IsoInstantTest` (novo), 4 arquivos | 5 testes novos; na JVM `Instant.parse` já aceita deslocamento, então **não há teste vermelho**: o ganho em Android 8–13 só se vê em aparelho | Corrigido (a validar em aparelho) | Uma única função; data ilegível passa a gerar `Timber.w` |
| 2026-12-23 | 2.10 | DAD-002 | `8ce85fe` | Os dois PagingSources (cada instância = uma geração da lista) | 2 PagingSources, 2 testes | 2 testes novos falhavam antes | Corrigido, **com ajuste do plano** | Dedup feito no `PagingSource`, e não no `DealsViewModel`, porque ali dá para testar sem Compose e zera a cada refresh |
| 2026-12-23 | 2.11 | COR-002 | `5fe6176` | `CheckPriceAlertsUseCase` (único chamador: worker), `PriceAlertDialog` | use case, diálogo, `core/domain/build.gradle.kts` (junit), `CheckPriceAlertsUseCaseTest` (novo) | Teste do limite zero falhava antes | Corrigido | Limite abaixo de 1% nunca dispara; slider 5%–100%, padrão 50% |
| 2026-12-23 | 2.12 | COR-003 | `125bdde` | `PriceAlertDialog` (único campo de preço) | `BrlInputParser.kt` (novo), `BrlInputParserTest` (novo, 6 testes), diálogo | Testes do parser; fluxo de tela é manual | Corrigido | Aceita `49,90`, `49.90`, `1.000,00`; erro visível no campo |
| 2026-12-23 | 2.13 | COR-012 | `471acd3` | `CheckPriceAlertsUseCase` | use case, teste | Teste do jogo grátis falhava antes | Corrigido | `MAX_PRICE` dispara com R$ 0 e `cut = 100` (D7 = A) |
| 2026-12-23 | 3.1 | TST-006 | `d172fa0` | `GameRepositoryImpl`, `MyListViewModel` (recebem `Clock`); `MyListScreen` mantém `System.currentTimeMillis` por ser Composable | `TimeModule.kt` (novo), 2 classes, baseline do detekt de `core/data` | Suíte completa | Corrigido | Hora injetável, base dos testes com `Clock.fixed` |
| 2026-12-23 | 3.2 | TST-002 (parte 1) | — (sem commit) | `CheckPriceAlertsUseCase` | — | Já coberto pelos testes criados no passo 2.11 | Absorvido | Nenhuma mudança necessária |
| 2026-12-23 | 3.3 | ARQ-002, TST-002 | `353ba03` | `PriceAlertWorker` (só ciclo de vida), `PriceAlertNotifier` (passa a implementar `AlertNotifier`) | `PriceAlertRunner.kt` (novo), `AlertNotifier`, `NotificationsModule`, worker, baseline, `PriceAlertRunnerTest` (novo) | Testes de caracterização do runner antes e depois da extração | Corrigido | Lógica de alertas testável na JVM, sem Android |
| 2026-12-23 | 3.4 | ASY-001, SOP-001 | `5447e4d` | `MainActivity.onStart`, manifesto, tela de Configurações (botão "Manter app ativo em background"), worker | `PriceMonitorService.kt` (removido), manifesto, `SettingsScreen/ViewModel`, `MainActivity.kt`, worker | Suíte completa; `setForeground` recusado não é testável sem WorkManager/Robolectric (roteiro manual) | Corrigido, **com desvio** | Serviço removido; foreground do worker passa a ser opcional. Permissões `FOREGROUND_SERVICE*` ficam: o `setForeground` do worker as exige |
| 2026-12-23 | 3.5 | CNF-003 (base) | `35d5898` | 6 pontos do runner | `SuspendRunCatching.kt` (novo, `core/domain`), `SuspendRunCatchingTest`, runner | Teste: cancelamento é relançado | Corrigido | `runCatching` deixa de engolir `CancellationException` no runner |
| 2026-12-23 | 3.6 | ASY-003 | `82c0024` | `AlertLogDao`, runner, `PriceAlertNotifier` | DAO, runner, notifier, testes | Testes novos falhavam antes | Corrigido | Log gravado antes de notificar e desfeito se a notificação falhar; sem notificação permitida, nada é gravado |
| 2026-12-23 | 3.7 | ASY-002 | `a881ed3` | Worker e runner | `RunReport`, `RunDecision`, worker, testes | Testes novos falhavam antes | Corrigido | Lote com falha refaz a verificação (retry até 5×) e depois termina como falha com motivo |
| 2026-12-23 | 3.8 | COR-004 | `673f0b3` | Fase 1 e 2 do runner, `CheckPriceAlertsUseCase` | runner, testes | Testes novos falhavam antes; 1 teste existente ajustado (ver abaixo) | Corrigido | Snapshot da lista guarda o preço de todas as lojas; o filtro de lojas vale só para o disparo |
| 2026-12-23 | 3.9 | COR-005 | `cd8f8c6` | `SavedGameEntity`, `SavedGameDao`, `MyListRepositoryImpl`, runner; interface de domínio `MyListRepository` não mudou | entidade, DAO, `DatabaseModule` (`MIGRATION_21_22`), schema `22.json`, runner, testes | `MigrationChainTest` falhou antes da migração; 4 testes novos do runner | Corrigido | **Banco v22**; keyshop consultado antes de comparar e só vale se tiver até 24h |
| 2026-12-23 | 3.10 | COR-007 | `500449b` | Dedup do runner; `Clock` agora no fuso do aparelho | runner, `NextRunCalculator`, `NextRunCalculatorTest` (novo), `TimeModule` | Testes de ciclo novos | Corrigido | Dedup por ciclo agendado; renotifica se o preço cair abaixo do último aviso |
| 2026-12-23 | 3.10/3.11 | DAD-005, DAD-004 | `803c3f8` | `DatabaseCleanup`, `SettingsViewModel.onScheduleChanged`, `SavedGameDao`, `GameDao`, `MyListRepositoryImpl` | DAOs, repositório, cleanup, VM, `DaoQueriesTest` e `SchemaDatabase` (novos) | Teste da poda falhou antes (mutação confirmada com o SQL antigo) | Corrigido | `alert_log` sobrevive a "Limpar cache" e à troca de horário; remover jogo remove o alerta; poda não apaga jogos salvos |
| 2026-12-23 | 3.12 | ASY-003 (D8) | — (sem commit) | `ProcessPhoenix.triggerRebirth` em `SettingsScreen` | — | Investigação (abaixo, ocorrência 8) | **Investigado, sem mudança** | Aguarda sua decisão |
| 2026-12-23 | 3.13 | OBS-002, ASY-004 | `d5753fa` | Worker, `PriceAlertScheduler.schedule()`, Configurações | `AlertRunStatus(Store)`, `AlertRunHealth`, `AlertRunRecorder`, worker, scheduler, `AlertRunStatusCard`, VM/tela, 3 arquivos de teste | 12 testes novos (saúde, registrador, relatório) | Corrigido | Status visível e catch-up de ciclo perdido |

## Verificação ao fim de cada onda

| Onda | Suíte completa | Comparação com a linha de base | Fluxos críticos | Observações |
| --- | --- | --- | --- | --- |
| 1 | `./gradlew testDebugUnitTest detekt ktlintCheck assembleDebug --continue`: **132 testes, 132 passam, 0 falham, 0 ignorados**; build, detekt e ktlint OK | Linha de base: 101 testes, 22 falhas. Agora: 0 falhas, e as 22 preexistentes foram corrigidas. 0 falhas novas. Avisos de compilação: os 4 já existentes (`GameRepositoryImpl`, `StaggeredAnimation`, `ViewToggleFab`, `MyListScreen`); nenhum em arquivo alterado por esta onda | Migração 2→3 e cadeia 9→21: testadas na JVM. Abertura do app, chaves e detalhe do jogo: **roteiro manual entregue ao usuário**, ainda não verificado em aparelho | O `androidTest` de migração do plano não foi criado (ver passo 1.4) |
| 2 | `./gradlew testDebugUnitTest detekt ktlintCheck assembleDebug --continue`: **186 testes, 186 passam, 0 falham, 0 ignorados**; build, detekt e ktlint OK | Linha de base: 101 testes, 22 falhas. Agora: 0 falhas, 0 falhas novas | Feed de Deals e Em alta, alertas e erros: cobertos por testes com serviços falsos; telas e notificação reais: roteiro manual | O passo 2.9 só se comprova em aparelho Android 8–13 |
| 3 | `./gradlew testDebugUnitTest detekt ktlintCheck assembleDebug --continue`: **236 testes, 236 passam, 0 falham, 0 ignorados**; build, detekt e ktlint OK | Linha de base: 101 testes, 22 falhas. Agora: 0 falhas, 0 falhas novas | Verificação de alertas (runner), migração 21→22, listas e poda de cache cobertos por testes na JVM; fluxos com aparelho (notificação real, foreground, boot) estão em `testes-manuais.md` | Banco passou a v22 |


## Testes existentes alterados

| Teste | Motivo | Confirmado pelo usuário em |
| --- | --- | --- |
| `GameDetailViewModelTest` (passo 1.8), asserção do texto de erro | O 2.2 passou a traduzir a mensagem técnica; o teste esperava o texto cru `"falha inesperada"`. Não muda regra de negócio, só o texto exibido | Dentro da aprovação do plano (FRT-004) |
| `PriceAlertRunnerTest` (passo 3.8), jogo sem alerta | Passou de `coVerify { itad.getPrices(deals = true, ...) }` para `coVerify(exactly = 0)` da consulta com `deals = true`, porque a fase 2 deixou de usar `deals=true` | Dentro da aprovação do plano (COR-004) |

## Ocorrências durante a execução

1. **Ajuste do plano no passo 1.4 (aprovação necessária só se discordar):** o plano previa um `MigrationTest` em `androidTest`. Como não há aparelho neste ambiente, fiz o teste na JVM com `org.xerial:sqlite-jdbc` (dependência só de teste), que roda aqui e no CI. A migração 2→3 não tem schema exportado (o `exportSchema` só passou a valer na v9), então o teste monta a tabela `alert_log` da v2 à mão, a partir da entidade do commit `54e2a2d~1`. As migrações 3→4 a 8→9 continuam sem teste (não há schema JSON para a v3 a v8).
2. **CNF-002, parte não feita:** o plano citava também "escritas sem exceção solta" (`SettingsViewModel`, `MyListViewModel`, `DealsViewModel`). Com o `ReplaceFileCorruptionHandler`, uma escrita só falha por erro de disco (`IOException`). Deixei para a Onda 8 junto com CNF-003 (helper `suspendRunCatching`), para não tratar o mesmo ponto duas vezes.
3. **Passo 1.3 (manual):** a proteção da branch `master` fica com você. Comando sugerido (você roda ou me autoriza): `gh api -X PUT repos/<dono>/<repo>/branches/master/protection` exigindo o check "Build & Unit Tests". Antes, confira no GitHub que o CI passou na branch `revisao/2026-12-17-geral`.
4. **Chave do IGDB:** `saveIgdbCredentials` agora lança `IllegalArgumentException` para caractere inválido (documentado só aqui; a interface `ApiKeyRepository` não mudou). O `SettingsViewModel` captura e mostra "inválida". Nenhum outro chamador existe (grep).5. **Desvio de Q11 no passo 2.2:** ver a linha do passo. Texto no mapeador, não em `strings.xml`.
6. **COR-012 ainda não está no `relatorio.md`:** o plano (D7) previu acrescentá-lo ao relatório. Será feito junto com a documentação da Onda 8.
7. **Efeito da correção 2.7:** a Home "Populares" pode carregar mais de 10 jogos na primeira carga.

8. **Investigação do passo 3.12 (reinício ao trocar a chave ITAD) — decisão sua.** A chave **não** fica presa em nenhum objeto: o `ApiKeyInterceptor` lê `getItadKeySync()` a cada requisição e `saveItadKey` atualiza o `StateFlow` na hora. Portanto o reinício não é necessário para a rede. O que ele resolve na prática: `DealsViewModel` e `SearchViewModel` usam `cachedIn(viewModelScope)`; se a aba Ofertas tiver carregado com erro por causa da chave antiga, ela mantém o erro até o ViewModel ser recriado. Para tirar o `ProcessPhoenix` com segurança seria preciso invalidar esses dois Pagers quando a chave mudar (mudança pequena, mas toca no feed). Efeito colateral do reinício: mata o processo, inclusive uma verificação de alertas em andamento. **Não alterei nada**; recomendo remover o reinício e invalidar os Pagers, se você concordar. Há ainda um risco relacionado: `validateItadKey` grava a chave candidata no armazenamento durante o teste e só restaura se falhar (uma verificação rodando nesse instante usaria a chave candidata).
9. **Banco v22 (passo 3.9):** a versão do banco passou de 21 para 22; o DROP planejado para a Onda 8 vira migração 22→23.
10. **Passo 3.4:** as permissões `FOREGROUND_SERVICE` e `FOREGROUND_SERVICE_DATA_SYNC` ficam no manifesto (o plano dizia "se mais nada as usa"; o `setForeground` do worker as usa). `NotificationConfigDataStore.isPushEnabled/setPushEnabled` ficam sem uso e saem na Onda 8 (QLD-005).


## Encerramento

Pendente.
