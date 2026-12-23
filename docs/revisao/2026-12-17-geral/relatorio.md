# Relatório de revisão — GameHunter (geral)

- **Status:** Aprovado em 2026-12-23
- **Data:** 2026-12-17
- **Escopo:** `app/`, `core/*` (domain, data, network, notifications, ui), `feature/*` (12 módulos), scripts Gradle, catálogo de versões, manifestos, recursos XML, `.github/`, `config/detekt/`, `docs/`. Fora do escopo: `build/`, `.gradle/`, `.kotlin/`, código gerado (KSP/Hilt), `.idea/`.
- **Versão analisada:** branch `fix/crashes`, commit `9b62237` (v1.25.14, versionCode 39, banco Room v21)
- **Skill:** revisao-sistema

## 1. Resumo executivo

O GameHunter é um app bem cuidado em vários pontos que costumam falhar em projetos desse porte. Os logs são desligados em release, não há segredo em nenhum commit de nenhuma branch, todas as conexões usam TLS, os timeouts são explícitos, as migrações 9→21 batem com os schemas exportados, o ciclo de vida da UI é respeitado e o Hilt está bem aplicado. Os maiores riscos estão em três lugares.

1. **Regra de negócio de preço e alerta.** Ela está espalhada em 7+ cópias que já divergiram. Há alertas falsos em massa alcançáveis com dois toques (padrão 0% e vírgula descartada no preço máximo). A aba Ofertas aceita preço keyshop em USD como se fosse BRL. O worker grava na Minha Lista um snapshot parcial de preços e compara alertas com preço keyshop velho.
2. **Worker de alertas.** O alerta do dia se perde em silêncio em falhas comuns: rede instável, cota de FGS no Android 15 e aparelho desligado no horário.
3. **Rede de segurança de engenharia desligada.** 22 dos 101 testes falham desde maio. O CI só roda para `master`, e a branch de trabalho acumula 75 commits e 21 versões sem gate. As regras de alerta, as migrações e os ViewModels não têm teste.

O que fazer primeiro: religar a rede de segurança (TST-001, DVO-001), corrigir os bugs de alerta e preço de esforço P (COR-001, COR-002, COR-003, DAD-001) e tornar o worker confiável (ASY-001, ASY-002, SOP-001). Depois, centralizar as regras de preço no domínio (QLD-001) com testes, porque essa é a causa de metade dos achados de corretude.

| Severidade | Quantidade |
| --- | --- |
| Crítica | 0 |
| Alta | 16 |
| Média | 43 |
| Baixa | 31 |
| **Total** | **90** |

**Principais riscos**

1. `COR-002` / `COR-003` — Alertas falsos em massa: o alerta percentual nasce com 0% e o campo de preço máximo descarta a vírgula ("49,90" vira R$ 4.990). Com o alerta global, toda a lista notifica todos os dias.
2. `COR-001` — A aba Ofertas troca a loja oficial por um preço keyshop em USD exibido como BRL ("Keyshop R$ 19,99" no lugar de US$ 19,99) e ainda marca HOT.
3. `ASY-001` / `ASY-002` — O worker de alertas termina com "sucesso" sem ter verificado nenhum preço quando a rede falha ou a FGS é negada. O usuário perde o alerta do dia sem nenhum aviso.
4. `TST-001` / `DVO-001` — 22 testes quebrados há 7 meses, e o CI não roda na branch onde o trabalho acontece. Nenhuma correção desta revisão tem rede de segurança até isso ser resolvido.
5. `DAD-001` — A migração 2→3 está incompleta. Quem tem banco v1/v2 trava o app em toda abertura, e a única saída apaga Minha Lista e alertas.
6. `SEG-001` — O build debug (debuggable) é assinado com a chave de release e a keystore circula entre os devs. Um APK debug instala por cima do release e permite ler os dados e as chaves do usuário.

## 2. Escopo, stack e método

- **Stack detectada:** Kotlin 2.0.21, Android (minSdk 26, target/compile 35, AGP 8.13.2, JVM 11 com desugaring), Jetpack Compose (BOM 2024.12.01, Material3, Navigation 2.8.5), Hilt 2.52, Room 2.6.1 (banco `dealhunter.db` v21), DataStore 1.1.2, EncryptedSharedPreferences (security-crypto 1.1.0-alpha06), Retrofit 2.11 + OkHttp 4.12 + kotlinx.serialization 1.7.3, Paging 3.3.4, WorkManager 2.10 + AlarmManager exato, Coil 3.0.4, Media3/ExoPlayer 1.5.1, Timber. Integrações externas: ITAD, RAWG, IGDB/Twitch (OAuth Client Credentials), Steam (API, Store, appreviews, páginas HTML), OpenCritic, Epic, FreeToGame, GamerPower, GG.deals, HowLongToBeat (engenharia reversa), ProtonDB, SteamCharts, GitHub Gist. Sem backend próprio; as chaves são fornecidas pelo usuário. Repositório GitHub **público**.
- **Estilo arquitetural:** Clean Architecture multimódulo (`feature → core/domain ← core/data`, `feature → core/ui`), inferido do `CLAUDE.md`, dos `build.gradle.kts` e dos imports. O grafo de módulos é acíclico, mas as features dependem de classes concretas de `core:data` (ARQ-001).
- **Ferramentas executadas:**
  - `./gradlew testDebugUnitTest detekt ktlintCheck assembleDebug --continue`: build debug OK; detekt OK (com 84 itens em baselines); ktlint OK. **Testes: 101, sendo 79 aprovados e 22 reprovados** (`core/data`: ProtonDbRepositoryImplTest 7, SteamPlayersRepositoryImplTest 7, TwitchRepositoryImplTest 8, todos com `Method get in android.util.LruCache not mocked`).
  - `git log`/`git log -S`/`git log --all -p` para hotspots, histórico de divergências e varredura de segredos em todas as branches (148 commits).
  - `gh api` (somente leitura): repositório público, `master` sem proteção de branch, último run de CI em 2026-04-30.
  - Diff automatizado entre os schemas Room exportados (v9 a v21) e as migrações escritas.
  - Cálculo de contraste WCAG a partir dos tokens de `core/ui/theme/Color.kt`.
  - Não executados: testes instrumentados (exigem dispositivo); SCA/CVE (sem ferramenta instalada); SAST dedicado; Accessibility Scanner e Macrobenchmark (exigem aparelho).
- **Dimensões avaliadas:** Arquitetura, Corretude, Qualidade, Linguagem (Kotlin/Android), Segurança, Privacidade, Performance, Confiabilidade, Assíncrono, Concorrência, Sistema operacional (Android), Redes, Testes, Observabilidade, Dados e APIs, Frontend e acessibilidade, DevOps, Operação, Custo, Escalabilidade, Documentação, Pessoas e processo.
- **Não se aplica:**
  - **IA/LLM:** nenhuma integração com modelos.
  - **Multi-tenancy e escalabilidade horizontal:** app cliente local, sem servidor.
  - **Kubernetes, containers e IaC:** inexistentes.
  - **BOLA/IDOR, JWT/OIDC e upload de arquivos:** sem backend nem contas.
  - **OpenAPI próprio, RFC 9457 e GraphQL:** o app só consome APIs.
  - **RPO/RTO, plantão, runbooks e SLOs:** app pessoal sem infraestrutura própria.
  - **Checklists de C++, Rust, .NET, Python e JS/TS:** linguagens ausentes no projeto.
- **Não verificável pelo código:**
  - CVEs das dependências (sem SCA).
  - Comportamento real de `Instant.parse` com offset em Android ≤ 13 (COR-006, exige emulador).
  - Semântica de `deals=true` em `games/prices/v3` da ITAD (a documentação respondeu 403).
  - Frequência real de respostas em USD da GG.deals e da ITAD.
  - Comportamento por OEM (Samsung, Xiaomi) e de teclados.
  - Desempenho medido (sem Macrobenchmark).
  - Uso real com TalkBack.
  - Termos de uso das APIs não oficiais.
  - Quem tem a keystore de release.

## 3. Apontamentos

### Visão geral

| ID | Severidade | Dimensão | Título | Esforço | Confiança | Status |
| --- | --- | --- | --- | --- | --- | --- |
| COR-001 | Alta | Corretude | Aba Ofertas aceita preço keyshop em USD como se fosse BRL | P | Alta | Aberto |
| COR-002 | Alta | Corretude | Alerta percentual nasce com 0% e dispara para todos os jogos | P | Alta | Aberto |
| COR-003 | Alta | Corretude | Campo "Preço máximo" descarta a vírgula: "49,90" vira R$ 4.990 | P | Alta | Aberto |
| COR-004 | Alta | Corretude | Worker grava na Minha Lista só as lojas do filtro do alerta | M | Alta | Aberto |
| COR-005 | Alta | Corretude | Alertas com keyshop comparam com preço GG.deals que nunca é atualizado pelo worker | M | Alta | Aberto |
| ASY-001 | Alta | Assíncrono | `setForeground()` incondicional: FGS negada vira 5 retries e "sucesso" sem checar preço | P | Alta | Aberto |
| ASY-002 | Alta | Assíncrono | Falhas de rede por lote são engolidas e o worker devolve `success` | M | Alta | Aberto |
| TST-001 | Alta | Testes | 22 testes unitários quebrados há 7 meses por `android.util.LruCache` | P | Alta | Aberto |
| DVO-001 | Alta | DevOps | CI só roda para `master`; a branch de trabalho não tem gate e `master` não tem proteção | P | Alta | Aberto |
| DAD-001 | Alta | Dados | Migração 2→3 incompleta: app trava ao abrir em instalações com banco v1/v2 | P | Alta | Aberto |
| QLD-001 | Alta | Qualidade | Regras de preço (melhor oferta, keyshop, HOT/ATL) copiadas em 7+ lugares e já divergentes | M | Alta | Aberto |
| COR-006 | Alta | Corretude | `Instant.parse` falha com timestamps ITAD com offset no Android 8–13 | P | Média | Aberto |
| SEG-001 | Alta | Segurança | Build debug assinado com a chave de release, mesmo applicationId, keystore compartilhada | M | Média | Aberto |
| TST-002 | Alta | Testes | Regras do alerta de preço sem nenhum teste | M | Alta | Aberto |
| PRF-001 | Alta | Performance | Um ExoPlayer por vídeo da descrição, todos tocando ao mesmo tempo, inclusive em background | M | Média | Aberto |
| PRF-002 | Alta | Performance | Refresh da Minha Lista: N requisições sequenciais e re-parse da lista inteira na main thread | M | Média | Aberto |
| ASY-003 | Média | Assíncrono | Notificação postada antes de gravar o `alert_log`: alerta duplicado ao reexecutar | P | Alta | Aberto |
| SOP-001 | Média | SO/Android | `PriceMonitorService`: FGS `dataSync` sem função, nunca parada, consome a cota do worker | P | Alta | Aberto |
| ASY-004 | Média | Assíncrono | Execução perdida não é recuperada (aparelho desligado, force-stop, suspensão de OEM) | M | Alta | Aberto |
| COR-007 | Média | Corretude | Dedup de 22h desalinhado da agenda: atraso suprime o alerta do dia seguinte | M | Alta | Aberto |
| DAD-002 | Média | Dados | Paginação por offset sem deduplicação: chave duplicada pode derrubar a aba Deals | P | Média | Aberto |
| DAD-003 | Média | Dados | Defaults dos DTOs escondem contrato quebrado: preço ausente vira "GRÁTIS" e melhor oferta | M | Alta | Aberto |
| COR-008 | Média | Corretude | Feed "Em alta" encerra a paginação no primeiro lote de 50 sem resultado | P | Alta | Aberto |
| COR-009 | Média | Corretude | `filterToStoreLeader` compara preços de moedas diferentes | P | Alta | Aberto |
| COR-010 | Média | Corretude | Filtro de lojas por substring: `contains("ea")` marca DRMs que não são da EA | P | Média | Aberto |
| COR-011 | Média | Corretude | Dinheiro em `Double` e percentual com truncamento num lugar e arredondamento em outro | M | Alta | Aberto |
| COR-012 | Média | Corretude | Alerta de preço máximo não dispara para jogo grátis (`current == 0`) | P | Alta | Aberto (acrescentado na execução, decisão D7) |
| SEG-002 | Média | Segurança | Credencial não normalizada vira header HTTP: caractere inválido derruba o app em loop | P | Média | Aberto |
| SEG-003 | Média | Segurança | "Testar" chave troca a chave global e, se cancelado, deixa a candidata gravada | P | Alta | Aberto |
| SEG-004 | Média | Segurança | Recuperação do EncryptedSharedPreferences apaga as chaves em qualquer erro e cai para texto puro | M | Alta | Aberto |
| RED-001 | Média | Redes | Backoff de 429 com `Thread.sleep` no interceptor, incompatível com o `callTimeout` | M | Alta | Aberto |
| CNF-001 | Média | Confiabilidade | Detalhe do jogo sem cache e sem rede fica vazio, sem erro nem "Tentar novamente" | P | Alta | Aberto |
| CNF-002 | Média | Confiabilidade | DataStore sem `corruptionHandler` e tema coletado sem `catch`: crash em loop na abertura | P | Alta | Aberto |
| CNF-003 | Média | Confiabilidade | `CancellationException` engolida de forma sistemática por `runCatching`/`catch (Exception)` | M | Alta | Aberto |
| PRF-003 | Média | Performance | N+1 no Room (`SELECT *` com HTML) e chamadas de rede sequenciais nos enriquecimentos | P | Alta | Aberto |
| PRF-004 | Média | Performance | Mesmo `appdetails` da Steam pedido até 5 vezes por abertura; cache ignorado para alguns jogos | M | Alta | Aberto |
| PRF-005 | Média | Performance | `SubcomposeAsyncImage` em itens de listas lazy | P | Média | Aberto |
| FRT-001 | Média | Frontend | Botão "Configurar agora" da aba Deals não faz nada | P | Alta | Aberto |
| FRT-002 | Média | Frontend | TalkBack: imagens clicáveis sem rótulo, sem semântica, alerta só por toque longo | M | Alta | Aberto |
| FRT-003 | Média | Frontend | Áudio do trailer continua em background e ignora o foco de áudio | P | Média | Aberto |
| FRT-004 | Média | Frontend | Telas de erro mostram a mensagem técnica crua da exceção, em inglês | P | Alta | Aberto |
| FRT-005 | Média | Frontend | Textos secundários com contraste abaixo de 4,5:1 | P | Alta | Aberto |
| TST-003 | Média | Testes | Vinte migrações Room sem nenhum teste (`room-testing` declarado e não usado) | M | Alta | Aberto |
| TST-004 | Média | Testes | PagingSources e `GameRepositoryImpl` (~2.600 linhas com fallback) sem testes | M | Alta | Aberto |
| TST-005 | Média | Testes | Nenhum teste de ViewModel nem de UI Compose | G | Alta | Aberto |
| OBS-001 | Média | Observabilidade | Release sem nenhum log; crashes só num arquivo local que depende do usuário | M | Alta | Aberto |
| OBS-002 | Média | Observabilidade | Não há como saber que os alertas de preço pararam de funcionar | P | Alta | Aberto |
| ARQ-001 | Média | Arquitetura | Features dependem de classes concretas de `core:data` e `core:notifications` | M | Alta | Aberto |
| ARQ-002 | Média | Arquitetura | `PriceAlertWorker` funciona como segundo repositório da Minha Lista, com formato JSON próprio | M | Alta | Aberto |
| ARQ-003 | Média | Arquitetura | Use cases só repassam; regras vivem em ViewModels, Screens, Worker e PagingSources | G | Alta | Aberto |
| QLD-002 | Média | Qualidade | Pipeline de deals triplicado (repositório + 2 PagingSources); correções chegam a uma cópia só | M | Alta | Aberto |
| QLD-003 | Média | Qualidade | `GameRepositoryImpl`: God class com 1955 linhas, 12 dependências e 30 métodos | G | Alta | Aberto |
| QLD-004 | Média | Qualidade | `GameDetailScreen.kt` com 2495 linhas e composable de 31 parâmetros | M | Alta | Aberto |
| QLD-005 | Média | Qualidade | Código morto em todas as camadas: ~1.000 linhas, 4 tabelas, SMTP em texto puro, 4+ dependências | M | Alta | Aberto |
| QLD-006 | Média | Qualidade | Versão do app em texto fixo na Settings divergiu do `versionName` em 28 commits | P | Alta | Aberto |
| QLD-007 | Média | Qualidade | Gate do detekt afrouxado e baseline regenerado para absorver dívida nova | P | Alta | Aberto |
| DVO-002 | Média | DevOps | Dependências com ~2 anos, sem SCA nem atualização automatizada | M | Média | Aberto |
| PRC-001 | Média | Processo | Branch de longa duração concentra 21 versões não integradas e sem tag | M | Alta | Aberto |
| OPS-001 | Média | Operação | Dados do usuário fora do backup e sem exportação: trocar de aparelho apaga tudo | M | Alta | Aberto |
| DAD-004 | Baixa | Dados | Tabela `games` (podada em 7 dias) é a única fonte de `publisher`/`steamAppId` dos jogos salvos | M | Alta | Aberto |
| DAD-005 | Baixa | Dados | "Limpar cache" zera a dedup; remover jogo deixa o alerta órfão | P | Alta | Aberto |
| SEG-005 | Baixa | Segurança | URLs vindas de APIs abertas sem allowlist de esquema/host | P | Alta | Aberto |
| SEG-006 | Baixa | Segurança | PendingIntent da notificação e atalhos estáticos com Intent implícito | P | Alta | Aberto |
| SEG-007 | Baixa | Segurança | FileProvider expõe o `filesDir` inteiro | P | Alta | Aberto |
| SEG-008 | Baixa | Segurança | Campos de chave com teclado comum e autocorreção; tela sem `FLAG_SECURE` | P | Média | Aberto |
| SEG-009 | Baixa | Segurança | `security-crypto` 1.1.0-alpha06: API alfa e descontinuada | M | Alta | Aberto |
| RED-002 | Baixa | Redes | Dez `OkHttpClient` independentes e nenhum cache HTTP | P | Alta | Aberto |
| RED-003 | Baixa | Redes | `HltbEndpointResolver` lê HTML/JS sem limite de bytes nem prazo global, segurando o Mutex | P | Alta | Aberto |
| PRV-001 | Baixa | Privacidade | `PRIVACIDADE.md`/`SEGURANCA.md` divergem do que o código faz | P | Alta | Aberto |
| PRV-002 | Baixa | Privacidade | Cookie fixo contorna o age gate da Steam para todos os usuários | P | Alta | Aberto |
| CNF-004 | Baixa | Confiabilidade | `async` de `getGame` sem proteção: exceção fora do `try` derruba o app | P | Alta | Aberto |
| CNF-005 | Baixa | Confiabilidade | `CrashReporter` corta o crash mais recente ao truncar; escrita não atômica | P | Alta | Aberto |
| CNC-001 | Baixa | Concorrência | `HltbEndpointResolver` guarda em cache o fallback obtido por falha | P | Alta | Aberto |
| CNC-002 | Baixa | Concorrência | `IgdbTokenAuthenticator`: perdedores do CAS terminam em 401 durante o refresh | P | Alta | Aberto |
| PRF-006 | Baixa | Performance | Feed de Deals com filtro de loja encadeia 3–4 round-trips sequenciais por página | P | Média | Aberto |
| PRF-007 | Baixa | Performance | Sem Baseline Profile nem Macrobenchmark | M | Alta | Aberto |
| FRT-006 | Baixa | Frontend | Carrossel da Home avança a cada 4 s sem pausa (TalkBack) | P | Alta | Aberto |
| FRT-007 | Baixa | Frontend | Alvos de toque menores que 48 dp | P | Média | Aberto |
| FRT-008 | Baixa | Frontend | Todas as strings da UI no código (0 `stringResource`) | G | Alta | Aberto |
| FRT-009 | Baixa | Frontend | Esquema de deep link `dealHunter` com maiúscula: links externos não abrem o app | P | Média | Aberto |
| TST-006 | Baixa | Testes | Testes e repositórios dependem do relógio real | P | Alta | Aberto |
| OBS-003 | Baixa | Observabilidade | Crash log sem tela atual, sem trilha e com horário sem fuso | P | Alta | Aberto |
| QLD-008 | Baixa | Qualidade | Keyshop identificado por 3 sentinelas diferentes; rótulo de UI usado como controle | P | Alta | Aberto |
| QLD-009 | Baixa | Qualidade | Mapeamento DTO→`Price` reimplementado inline, divergindo do `ItadMapper` | P | Alta | Aberto |
| ARQ-004 | Baixa | Arquitetura | `core:domain` é módulo Android com Compose runtime, Paging Android e `UiState` | M | Alta | Aberto |
| LNG-001 | Baixa | Linguagem | Nomes totalmente qualificados no meio do código escondem dependências | P | Alta | Aberto |
| LNG-002 | Baixa | Linguagem | Preferências enumeradas como `String` com parse inconsistente; números mágicos de tempo | P | Alta | Aberto |
| DOC-001 | Baixa | Documentação | Documentação defasada; o único documento atual (`CLAUDE.md`) não é versionado | P | Alta | Aberto |
| DOC-002 | Baixa | Documentação | Sem registro de decisões de arquitetura (ADRs) | P | Alta | Aberto |
| DVO-003 | Baixa | DevOps | Higiene do pipeline: ações por tag, sem `permissions`, sem scanner de segredos, APK debug publicado | P | Alta | Aberto |

### Detalhamento

#### COR-001 — Aba Ofertas aceita preço keyshop em USD como se fosse BRL

- **Severidade:** Alta · **Esforço:** P · **Confiança:** Alta (código); Média (frequência)
- **Dimensão e referência:** Corretude › Dinheiro ("moeda armazenada junto com o valor"); Dados › respostas de terceiros validadas
- **Onde:** `core/data/.../repository/paging/DealsPagingSource.kt:182-193`; `core/data/.../repository/paging/PopularDealsPagingSource.kt:274-284`. A guarda correta já existe em `GameRepositoryImpl.kt:1787-1791` e `GgDealsMapper.kt:9-11`.
- **Evidência:**

  ```kotlin
  // DealsPagingSource.kt:182 (idêntico em PopularDealsPagingSource.kt:274)
  val keyshopPrice = keyshopData[steamAppId.toString()]?.prices?.currentKeyshops?.toDoubleOrNull()
      ?: return@map deal
  if (keyshopPrice < deal.salePrice && substituteStore) {
      deal.copy(salePrice = keyshopPrice, storeName = "Keyshop", savings = newSavings, ...)
  // GameRepositoryImpl.kt:1791 (Home, com guarda): if (!ggPrices.currency.isInCurrency("BRL")) return@map deal
  ```

- **Impacto prático:** para jogos sem mercado keyshop brasileiro, a GG.deals responde em USD mesmo com `region=br`, e o próprio projeto documenta isso em `GgDealsMapper.kt`. Na aba Ofertas, um jogo a R$ 99,90 na Steam aparece como "Keyshop R$ 19,99" (o valor em US$ com a moeda herdada do deal BRL), com desconto recalculado para ~80%. O `applyAtl` então o marca HOT, e o `filterToStoreLeader` exclui o deal legítimo da loja escolhida. É preço errado de forma sistemática para toda uma classe de jogos, em todos os filtros e ordenações da aba. O bug foi corrigido na Home em `1b3ae75`, mas não chegou às duas cópias dos PagingSources (causa estrutural em QLD-002).
- **Sugestão de mitigação:** nos dois `enrichWithKeyshop`, trocar a leitura crua do DTO por `dto.toKeyshopPrice()`, que já filtra BRL, e exigir `deal.currency == "BRL"` antes de substituir. A unificação das três cópias fica em QLD-002.
- **Como verificar a correção:** teste unitário do PagingSource com `GgDealsApiService` falso que responde `{currentKeyshops:"9.99", currency:"USD"}` e um deal ITAD em BRL de 49,90. O deal deve sair intacto (loja oficial, sem HOT).
- **Status:** Aberto

#### COR-002 — Alerta percentual nasce com 0% e dispara para todos os jogos

- **Severidade:** Alta · **Esforço:** P · **Confiança:** Alta (verificado pelo coordenador)
- **Dimensão e referência:** Corretude › "Regras configuráveis com valor padrão seguro"; "Percentuais com escala e limites validados"
- **Onde:** `feature/my-list/.../components/PriceAlertDialog.kt:61` (tipo padrão PERCENTAGE), `:63-68` (slider inicial 0f), `:163` (`valueRange = 0f..100f`), `:249-251` (salva sem validar); `core/domain/.../usecase/CheckPriceAlertsUseCase.kt:39`
- **Evidência:**

  ```kotlin
  ...?.coerceIn(0f, 100f) ?: 0f                                  // PriceAlertDialog.kt:68
  AlertType.PERCENTAGE -> price.cut >= alert.threshold.toInt()     // CheckPriceAlertsUseCase.kt:39 — cut >= 0 sempre verdadeiro
  ```

- **Impacto prático:** basta abrir "Alerta global" e tocar em Salvar sem mexer no slider para que todo jogo salvo, mesmo sem desconto, gere notificação em cada execução (uma por dia por jogo, por causa da dedup de 22h). É alerta falso em massa com dois toques, e o badge "alerta ativo" da Minha Lista também acende para todos os jogos.
- **Sugestão de mitigação:** slider de 5% a 100% com padrão de 50% (premissa Q7). No `CheckPriceAlertsUseCase`, tratar `threshold <= 0` como "nunca dispara", como defesa no domínio para os alertas já gravados com 0.
- **Como verificar a correção:** teste unitário do use case com PERCENTAGE, threshold 0 e preço com `cut = 0`, esperando lista vazia. Teste de UI: o slider não chega a 0.
- **Status:** Aberto

#### COR-003 — Campo "Preço máximo" descarta a vírgula: "49,90" vira R$ 4.990

- **Severidade:** Alta · **Esforço:** P · **Confiança:** Alta (código, verificado pelo coordenador); Média (teclado do usuário)
- **Dimensão e referência:** Corretude › formatos brasileiros; Dados › validação de entrada
- **Onde:** `feature/my-list/.../components/PriceAlertDialog.kt:174` e `:253`
- **Evidência:**

  ```kotlin
  onValueChange = { priceText = it.filter { c -> c.isDigit() || c == '.' } },  // :174
  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),       // :176
  priceText.toDoubleOrNull() ?: return@TextButton                               // :253
  ```

- **Impacto prático:** em pt-BR, o teclado decimal (Gboard, Samsung) oferece `,`. A vírgula some sem aviso: "49,90" vira "4990" e o alerta fica `MAX_PRICE ≤ 4990`, que praticamente qualquer jogo satisfaz, gerando notificações falsas diárias para a lista inteira se o alerta for global. No sentido inverso, "1.000" é aceito como R$ 1,00. Uma entrada como "4.9.9" faz o botão Salvar não responder, sem mensagem.
- **Sugestão de mitigação:** parser `BrlInputParser` testável que aceite `,` e `.` (no máximo um separador decimal e duas casas) e valide `> 0`. Mostrar a prévia formatada com `PriceFormatter` e erro no campo.
- **Como verificar a correção:** testes do parser: "49,90" → 49.9; "49.90" → 49.9; "1.000,00" → 1000.0 (ou rejeição explícita); "abc" → erro visível.
- **Status:** Aberto

#### COR-004 — Worker grava na Minha Lista só as lojas do filtro do alerta

- **Severidade:** Alta · **Esforço:** M · **Confiança:** Alta (fase 1); Média (fase 2, depende da semântica de `deals=true`)
- **Dimensão e referência:** Corretude › "Regras escritas uma vez só"; Dados › integridade dos dados persistidos
- **Onde:** `core/notifications/.../PriceAlertWorker.kt:160-198` (fase 1), `:242-262` (fase 2); `core/data/.../dao/SavedGameDao.kt:55-60`
- **Evidência:**

  ```kotlin
  val shopsParam = itadStoreIds.takeIf { it.isNotEmpty() }?.joinToString(",")                 // :167
  itadApiService.getPrices(country = "BR", vouchers = true, shops = shopsParam, ids = batch)   // :173
  priceUpdates += PriceUpdate(priceDto.id, serializePrices(freshPrices), now)                   // :196 — snapshot "fresco"
  itadApiService.getPrices(country = "BR", deals = true, vouchers = true, ids = batch)          // :243 — fase 2
  ```

- **Impacto prático:** com um alerta (por jogo ou global) restrito a uma loja, por exemplo a Steam, a fase 1 grava só os preços da Steam como snapshot completo e marca o jogo como atualizado. A Minha Lista passa a mostrar a Steam como melhor preço e esconde GOG, Nuuvem e outras, possivelmente mais baratas. O refresh da tela não corrige porque o snapshot tem menos de 24h. Se `deals=true` significar "só preços com desconto", a fase 2 também perde as lojas a preço cheio.
- **Sugestão de mitigação:** atualizar o snapshot sempre com `getPrices` sem `shops` e sem `deals` (como `getGamePricesBatch`) e aplicar o filtro de lojas só na avaliação do alerta, que o `CheckPriceAlertsUseCase` já faz via `storeIds`. Premissa Q8: o snapshot sempre contém todas as lojas permitidas.
- **Como verificar a correção:** teste do worker com `ItadApiService` falso, alerta com `storeIds=[61]`, Steam a R$ 50 e GOG a R$ 30. O snapshot deve ter as duas lojas e o alerta deve ser avaliado só contra a Steam.
- **Status:** Aberto

#### COR-005 — Alertas com keyshop comparam com preço GG.deals que nunca é atualizado pelo worker

- **Severidade:** Alta · **Esforço:** M · **Confiança:** Alta
- **Dimensão e referência:** Corretude › comportamento definido para cada caso; Dados › integrações externas
- **Onde:** `core/notifications/.../PriceAlertWorker.kt:203-208`, `:343-372` (`withKeyshop` usa o valor persistido); o construtor (`:63-74`) não injeta `GgDealsApiService`; o keyshop só é atualizado em `MyListViewModel.kt:353-368` e `GameDetailViewModel.kt:600-605`
- **Evidência:**

  ```kotlin
  freshPrices.withKeyshop(game.keyshopPrice, game.keyshopCurrency)   // valor persistido, sem data
  ```

- **Impacto prático:** o worker existe para quem não abre o app, e para esse usuário o preço keyshop gravado no dia em que salvou o jogo segue sendo comparado ao limite todos os dias. Se o keyshop subiu de R$ 40 para R$ 70, um alerta "≤ R$ 50" continua disparando "Keyshop R$ 40" (alerta falso). Se o keyshop caiu, o alerta não dispara (alerta perdido). Como `saved_games` não guarda a data do preço keyshop, nem dá para descartar valores velhos.
- **Sugestão de mitigação:** no worker, buscar `getKeyshopPricesBatch` (até 100 IDs por chamada) para os jogos com alerta e persistir o resultado. Alternativa mínima: coluna `keyshopUpdatedAt` e ignorar keyshop com mais de 24h no alerta.
- **Como verificar a correção:** teste do worker com keyshop persistido a R$ 40, GG.deals falso respondendo R$ 70 e alerta MAX_PRICE 50. Não deve haver notificação, e `saved_games.keyshopPrice` deve passar a 70.
- **Status:** Aberto

#### ASY-001 — `setForeground()` incondicional: FGS negada vira 5 retries e "sucesso" sem checar preço

- **Severidade:** Alta · **Esforço:** P · **Confiança:** Alta (mecanismo, verificado pelo coordenador); Média (frequência)
- **Dimensão e referência:** Assíncrono › política de retry, "ausência de execução gera alerta"; documentação do WorkManager ("envolva `setForeground()` em try/catch")
- **Onde:** `core/notifications/.../PriceAlertWorker.kt:102-111` e `:338-341`; agravante: `PriceMonitorService.kt` + `MainActivity.kt:90-98` (SOP-001)
- **Evidência:**

  ```kotlin
  override suspend fun doWork(): Result = runCatching {
      if (runAttemptCount >= 5) { ...; return Result.success() }
      setForeground(getForegroundInfo())   // lança no Android 12+ se a FGS for barrada
      ...
  }.getOrElse { e -> Timber.e(e, "PriceAlertWorker falhou"); Result.retry() }
  ```

- **Impacto prático:** no Android 12+, iniciar FGS a partir do background só funciona com isenção, e os retries (backoff de 5, 10, 20 e 40 min) e as execuções que esperam rede rodam fora da janela de isenção do alarme. No Android 15+ (targetSdk 35), a cota de 6h/24h de `dataSync` é compartilhada com o `PriceMonitorService`, que começa ao abrir o app e nunca para. Exemplo: o usuário abre o app às 21h, a cota se esgota de madrugada e, no alarme das 12h, o `setForeground` falha. O resultado é 5 retries e depois `Result.success()` sem ter consultado nenhum preço. O alerta do dia (ou da semana, no modo semanal) se perde sem registro.
- **Sugestão de mitigação:** tratar a promoção a foreground como opcional (`runCatching { setForeground(...) }.onFailure { Timber.w(...) }`), já que o trabalho é curto e `setExpedited` dispensa FGS no Android 12+. Melhor ainda, chamar só em API < 31. Remover o `PriceMonitorService` (SOP-001, decisão Q2). Trocar o `success` do teto por `failure` com o motivo e registrar o resultado (OBS-002).
- **Como verificar a correção:** emulador API 35 com a cota de FGS esgotada e o alarme disparado em background. O worker deve concluir as fases (`pricesUpdatedAt` atualizado). Teste com `TestListenableWorkerBuilder` em que `setForeground` lança exceção: o processamento deve ocorrer mesmo assim.
- **Status:** Aberto

#### ASY-002 — Falhas de rede por lote são engolidas e o worker devolve `success`

- **Severidade:** Alta · **Esforço:** M · **Confiança:** Alta (verificado pelo coordenador)
- **Dimensão e referência:** Assíncrono › "Cada item em lote tem resultado rastreável"; Confiabilidade › "Nenhum catch que só registra e engole o erro"
- **Onde:** `core/notifications/.../PriceAlertWorker.kt:170-231` (fase 1; `onFailure` só loga em `:230`), `:240-267`, `:276-308`, `:337`
- **Evidência:**

  ```kotlin
  gameIds.chunked(BATCH_SIZE).forEach { batch ->
      runCatching { val prices = itadApiService.getPrices(...) ... }
          .onFailure { Timber.e(it, "Erro ao verificar preços para batch $batch") }
  }
  ...
  Result.success()
  ```

- **Impacto prático:** se a ITAD responder 5xx, 401 ou 429, ou a rede cair durante a fase 1, todos os lotes falham, nenhum match é encontrado e o worker devolve `success`. O retry do WorkManager só é acionado por exceções fora dos lotes, justamente as que tendem a se repetir. Falhas transitórias no horário agendado são comuns no celular (sinal fraco, troca de rede, Doze). O usuário fica sem o alerta até o próximo ciclo (24h, ou 7 dias no modo semanal), sem nenhum aviso.
- **Sugestão de mitigação:** contar os lotes que falharam na fase 1. Se algum falhou e `runAttemptCount < N`, devolver `Result.retry()`. O `alert_log`, já corrigido em ASY-003, evita duplicar notificações. As fases 2 e 3 (cache e ATL) podem seguir tolerantes. Persistir o resultado da execução (OBS-002).
- **Como verificar a correção:** teste do worker com `getPrices` lançando `IOException`, esperando `Result.retry()`. Com sucesso parcial, a nova tentativa não deve repetir notificações.
- **Status:** Aberto

#### TST-001 — 22 testes unitários quebrados há 7 meses por `android.util.LruCache`

- **Severidade:** Alta · **Esforço:** P · **Confiança:** Alta (executado)
- **Dimensão e referência:** Testes › "testes instáveis ou quebrados são corrigidos, não ignorados"; Processo › suíte verde como gate
- **Onde:** `core/data/.../repository/ProtonDbRepositoryImpl.kt:3,32`; `SteamPlayersRepositoryImpl.kt:3,44-45`; `TwitchRepositoryImpl.kt:3,55-56`. Introduzido em `d02e18d` (2026-05-23, "perf(memory): ... LruCache em singletons").
- **Evidência:**

  ```text
  java.lang.RuntimeException: Method get in android.util.LruCache not mocked.
    at com.dealhunter.app.core.data.repository.ProtonDbRepositoryImpl.getReport(ProtonDbRepositoryImpl.kt:36)
  ```

  Linha de base: 101 testes, 22 reprovados (ProtonDb 7, SteamPlayers 7, Twitch 8).

- **Impacto prático:** 3 das 9 suítes de `core/data` (22 de 53 testes) não protegem nada desde maio, e regressões em ProtonDB, SteamPlayers e Twitch passam despercebidas. Com a suíte sempre vermelha, ignorar falhas vira hábito, e nenhuma correção desta revisão terá uma linha de base limpa para comparar.
- **Sugestão de mitigação:** trocar `android.util.LruCache` por um LRU em Kotlin puro em `core/data/util` (`LinkedHashMap(accessOrder = true)` + `removeEldestEntry`, sincronizado). Isso também tira a dependência Android do repositório. Descartados: `unitTests.isReturnDefaultValues = true` (o `get` passa a devolver sempre null e mascara os testes de cache) e Robolectric (custo alto para o ganho).
- **Como verificar a correção:** `./gradlew :core:data:testDebugUnitTest` com 53/53 verdes.
- **Status:** Aberto

#### DVO-001 — CI só roda para `master`; a branch de trabalho não tem gate e `master` não tem proteção

- **Severidade:** Alta · **Esforço:** P · **Confiança:** Alta
- **Dimensão e referência:** DevOps › "Políticas de branch obrigam PR e build verde"; Processo › integração frequente
- **Onde:** `.github/workflows/ci.yml:3-7` (`pull_request` e `push` só em `branches: [master]`); `gh api repos/.../branches/master/protection` → 404; `docs/WORKFLOW.md:48-50` ("PR sempre", "CI obrigatório")
- **Evidência:** `git rev-list --left-right --count master...fix/crashes` → `0 75`; último run do CI em 2026-04-30.
- **Impacto prático:** 75 commits e 21 versões (v1.19 a v1.25.14) foram entregues sem build, lint ou testes no CI, e a quebra de TST-001 passou 7 meses sem ser vista. O processo documentado ("PR sempre, CI obrigatório") não acontece na prática.
- **Sugestão de mitigação:** disparar o CI em `push` para todas as branches (ou `fix/**`, `feat/**`) e em todo PR. Ativar a proteção de `master` exigindo o check "Build & Unit Tests" verde.
- **Como verificar a correção:** um push na branch dispara o workflow, e o merge em `master` fica bloqueado com CI vermelho.
- **Status:** Aberto

#### DAD-001 — Migração 2→3 incompleta: app trava ao abrir em instalações com banco v1/v2

- **Severidade:** Alta · **Esforço:** P · **Confiança:** Alta (verificado pelo coordenador)
- **Dimensão e referência:** Dados › "Migrações versionadas e compatíveis com a versão anterior"
- **Onde:** `core/data/.../di/DatabaseModule.kt:37-53` (`MIGRATION_2_3` só cria `price_alerts`), `:283` (só `fallbackToDestructiveMigrationOnDowngrade`); `AlertLogEntity.kt:14-19`; commit `54e2a2d` (v2→v3 adicionou 6 colunas a `alert_log`)
- **Evidência:**

  ```kotlin
  // 54e2a2d (version = 2 → 3) adicionou ao AlertLogEntity:
  +    val storeName: String = "", val storeId: String = "", val alertType: String = "",
  +    val threshold: Double = 0.0, val discount: Int = 0, val dealUrl: String = "",
  // MIGRATION_2_3 apenas: CREATE TABLE IF NOT EXISTS price_alerts (...)
  ```

- **Impacto prático:** quem instalou entre 22/03 e 03/04/2026 (banco v1/v2) e só agora atualiza passa por toda a cadeia até a 21. No fim, o Room lança `IllegalStateException: Migration didn't properly handle: alert_log`, e o app trava em **toda** abertura. A única saída é "Limpar dados", que apaga Minha Lista, alertas e wishlist. A severidade fica acima da matriz (impacto grave × probabilidade baixa = Média) porque o efeito é crash permanente com perda de dados para quem cair no caso, e a correção leva minutos.
- **Sugestão de mitigação:** acrescentar à `MIGRATION_2_3` os 6 `ALTER TABLE alert_log ADD COLUMN ... NOT NULL DEFAULT ...` no padrão da `MIGRATION_4_5`. Conferir 1→2 e 3→4 contra as entidades de `6d7243b` e `1fda4f1`. A rede de segurança fica em TST-003.
- **Como verificar a correção:** teste instrumentado com `MigrationTestHelper` que cria o banco v2 com o SQL da época e roda `runMigrationsAndValidate(21, ...)` sem exceção. O `alert_log` deve ficar com 12 colunas.
- **Status:** Aberto

#### QLD-001 — Regras de preço (melhor oferta, keyshop, HOT/ATL) copiadas em 7+ lugares e já divergentes

- **Severidade:** Alta · **Esforço:** M · **Confiança:** Alta
- **Dimensão e referência:** Qualidade › duplicação, shotgun surgery; Corretude › "Regras escritas uma vez só". Consolida achados equivalentes de Corretude (HOT/ATL) e Testes (cópias sem teste).
- **Onde:**
  - **Melhor oferta e mescla do keyshop:** `core/ui/.../util/BestOfferResolver.kt:17-71` (só o detalhe usa); `MyListScreen.kt:382-404`; `MyListViewModel.kt:272-302,416-446`; `PriceAlertWorker.kt:343-372`.
  - **HOT/ATL:** `ItadMapper.kt:26-28`; `PopularDealsPagingSource.kt:124-126,311-316`; `GameRepositoryImpl.kt:1353-1355,1740-1745`; `DealsPagingSource.kt:220-225`; `MyListScreen.kt:464-480`; `GameDetailScreen.kt:2347-2348`; `BestOfferResolver.kt:43,55-58`. `getGamePrices` nem mapeia `flag` (`GameRepositoryImpl.kt:367-379`).
- **Evidência:**

  ```kotlin
  // BestOfferResolver.kt:43 (detalhe): ATL do keyshop = mínimo histórico DO KEYSHOP, com <=
  val isAtl = keyshopPrice.historicalLow?.let { keyshopPrice.currentPrice <= it } == true
  // MyListScreen.kt:465-473 (lista): keyshop comparado ao ATL das lojas ITAD, com == em Double
  if (useKeyshop) { atlPrice != null && displayPrice < atlPrice }   // → HOT
  ```

  O mesmo guard de moeda foi adicionado em 4 commits separados (`446acce`, `7188a80`, `8655a87`, `9a0d559`). `9a0d559` corrigiu um bug causado por essa duplicação e criou `resolveBestOffer` como "fonte única", mas a Minha Lista e o worker seguem com cópias próprias.

- **Impacto prático:** o mesmo jogo, com o mesmo preço keyshop, aparece como "HOT, novo mínimo histórico" no card da Minha Lista e no feed (keyshop quase sempre fica abaixo do ATL oficial) e como "não é mínimo histórico" no `BestOfferCard` e no texto compartilhado do detalhe. O cálculo de desconto do keyshop tem três variantes de fallback de `regular`. Qualquer mudança de regra (moeda, flag de ignorar, keyshop no alerta) exige editar 7+ trechos em 3 módulos, e só a cópia do detalhe tem teste.
- **Sugestão de mitigação:** centralizar em `core:domain`, como funções puras (premissa Q9; descartados: manter em `core:ui`, o que obrigaria o worker a depender de Compose, ou levar para `core:data`, o que mantém ARQ-001):
  - `resolveBestOffer`, com uma variante para `SavedGame`;
  - `mergeKeyshop(prices, keyshop)`;
  - `DealTagResolver.resolve(current, currency, flag, atl, source = OFICIAL|KEYSHOP)`, com o keyshop comparado ao mínimo do próprio canal keyshop (premissa Q6).

  Card, ordenação, badges, alerta e feed passam a consumir essas funções. Mapear `flag` em `getGamePrices`. Os testes existentes de `resolveBestOffer` (`ShareUtilTest`) vão para `BestOfferResolverTest` no domínio, com tabela de casos.
- **Como verificar a correção:** `grep -rn 'flag == "N"\|keyshopCurrency ==' feature core` só na implementação de domínio. Teste tabular (flag N/H/null × current </=/> ATL × keyshop/oficial × moeda divergente). Card da lista e card do detalhe com o mesmo preço, desconto e selo para o mesmo jogo.
- **Status:** Aberto

#### COR-006 — `Instant.parse` falha com timestamps ITAD com offset no Android 8–13

- **Severidade:** Alta · **Esforço:** P · **Confiança:** Média (o formato com offset está confirmado; o comportamento por versão vem do histórico do JDK e precisa ser confirmado em emulador)
- **Dimensão e referência:** Corretude › Datas ("instantes em UTC", parse testável); Dados › contratos das APIs consumidas
- **Onde:** `core/network/.../mapper/ItadMapper.kt:89-98`; `GameRepositoryImpl.kt:1814-1823` (usado em `:455`, `:541`, `:552`, `:571`); `PopularDealsPagingSource.kt:323-332`; `PriceAlertWorker.kt:284-291`. Modelo correto no próprio projeto: `GameRepositoryImpl.kt:1898-1913` (`OffsetDateTime.parse`, com o comentário "ITAD entrega … datetime offset").
- **Evidência:**

  ```kotlin
  return try { java.time.Instant.parse(timestamp).toEpochMilli() } catch (e: Exception) { 0L }
  // ITAD: "timestamp": "2026-11-18T01:08:29+01:00"
  ```

- **Impacto prático:** `Instant.parse` (formato `ISO_INSTANT`) só aceita offset a partir do JDK 12 (JDK-8166138), e o Android só alinhou o java.time ao OpenJDK 17 no Android 14. Com minSdk 26, o desugaring não substitui o java.time da plataforma. Em Android 8–13, todos os timestamps da ITAD viram 0, com quatro efeitos:
  - as janelas "Último ano" e "3 meses" do mínimo histórico mostram só o preço atual (`GameDetailViewModel.kt:578-588`);
  - `getBundles` esconde todo bundle com data de expiração;
  - o gráfico de histórico perde o eixo temporal;
  - o ATL da Minha Lista fica sem data.

  Os testes rodam na JVM 17, onde o parse funciona, e não pegam o problema.
- **Sugestão de mitigação:** um único `parseIsoInstant(raw)` (`OffsetDateTime.parse(raw).toInstant()`, com fallback para sufixo Z e para data pura), substituindo as 4 cópias de `parseTimestamp`, com `Timber.w` quando cair no 0.
- **Como verificar a correção:** teste unitário com "2026-11-18T01:08:29+01:00", "…Z" e "2026-04-15". Teste em emulador API 30 ou 33 confirmando as janelas preenchidas no detalhe.
- **Status:** Aberto

#### SEG-001 — Build debug assinado com a chave de release, mesmo applicationId, keystore compartilhada

- **Severidade:** Alta · **Esforço:** M · **Confiança:** Média (o código é inequívoco; a probabilidade depende de como os APKs circulam)
- **Dimensão e referência:** Segurança › MASVS-CODE-2 / MASVS-RESILIENCE-2 (app debuggable), CWE-489, CWE-320 (gestão de chaves)
- **Onde:** `app/build.gradle.kts:51-55` (debug com `isDebuggable = true` e `signingConfig = "app"`) e `:64` (release com a mesma chave), sem `applicationIdSuffix`; `local.properties.example`; `docs/SETUP_DEV.md:12-16,55-58` ("keystore compartilhado entre os devs", "passado por canal privado"); `.gitignore:17` cobre `*.keystore`, mas não `*.jks` (o arquivo documentado é `dealhunter-release.jks`)
- **Evidência:**

  ```kotlin
  debug {
      isDebuggable = true
      // Sem applicationIdSuffix: mesmo package ID em debug e release ...
      if (hasKeystore) signingConfig = signingConfigs.getByName("app")
  }
  ```

- **Impacto prático:**
  1. Qualquer APK debug instala como atualização sobre o release de um usuário. Com `debuggable=true`, quem tiver ADB lê o sandbox inteiro via `run-as` (Room, DataStore, crash log) e pode anexar o depurador ao processo, onde as chaves ficam em claro nos `StateFlow` do `ApiKeyDataStore`. O logcat do debug também imprime as URLs com `key=` (ITAD, gg.deals, RAWG).
  2. Em app distribuído por APK (premissa Q1), a assinatura é a única âncora de autenticidade das atualizações. Com a chave de release em cada máquina de dev e trafegando por "canal privado", o comprometimento de qualquer uma permite assinar um APK adulterado que o Android aceita como update e que herda os dados e as chaves de quem instalar.
  3. Sem a regra `*.jks`, um `git add .` publicaria a keystore no repositório público. O histórico foi verificado e ela nunca foi commitada.
- **Sugestão de mitigação:** debug com a chave debug de cada máquina e `applicationIdSuffix = ".debug"`, para que as variantes coexistam. A chave de release fica com uma pessoa só (ou em segredo de CI). Adicionar `*.jks` e `*.p12` ao `.gitignore`. Se a chave circulou amplamente, avaliar rotação via APK Signature Scheme v3 (`apksigner rotate --lineage`).
- **Como verificar a correção:** `apksigner verify --print-certs` no debug e no release mostra SHA-256 diferentes. `adb install app-debug.apk` instala `com.dealhunter.app.debug` ao lado do release. `git check-ignore -v x.jks` retorna a regra.
- **Status:** Aberto

#### TST-002 — Regras do alerta de preço sem nenhum teste

- **Severidade:** Alta · **Esforço:** M · **Confiança:** Alta
- **Dimensão e referência:** Testes › "Cada regra de negócio relevante tem teste, incluindo bordas"
- **Onde:**
  - `core/domain/.../usecase/CheckPriceAlertsUseCase.kt:16-41`: Kotlin puro; `core/domain` não tem nenhuma dependência de teste.
  - `core/notifications/.../NextRunCalculator.kt:14-38`: puro, recebe `now`; `core/notifications` não tem dependência de teste.
  - `PriceAlertWorker.kt:102-372`: dedup, agrupamento por filtro, `withKeyshop`, teto de tentativas.
  - `StoreFilterUtil.kt:227` (`isShopAllowed`): 0 referências em `StoreFilterUtilTest.kt`.
- **Evidência:** a busca por `*Test.kt` desses nomes não retorna nada. Os achados COR-002, COR-004, COR-005, COR-007, ASY-001, ASY-002 e ASY-003 estão todos nesse caminho, e `docs/operacao/TESTES.md` já lista bugs de produção na mesma área.
- **Impacto prático:** uma regressão em qualquer dessas funções significa alerta que não dispara (o usuário perde a promoção) ou que dispara errado (spam). Como o worker devolve `success` mesmo assim, não há nenhum sinal. Esse caminho já teve 4 commits de correção em campo.
- **Sugestão de mitigação:**
  - Adicionar `testImplementation(libs.junit)` em `core/domain` e `core/notifications`.
  - `CheckPriceAlertsUseCaseTest`: lojas vazias, keyshop incluído e excluído, `cut == threshold`, `current == 0`, alerta desligado.
  - `NextRunCalculatorTest`: `America/Sao_Paulo` e um fuso com horário de verão; horário já passado, horário igual a agora, WEEKLY.
  - Testes de `isShopAllowed`.
  - Worker: extrair o miolo para uma função pura, ou usar `TestListenableWorkerBuilder` com MockK.
- **Como verificar a correção:** testes no `testDebugUnitTest`. Mutação manual (`>=` → `>` em PERCENTAGE; `isAfter` → `!isBefore`): algum teste deve falhar.
- **Status:** Aberto

#### PRF-001 — Um ExoPlayer por vídeo da descrição, todos tocando ao mesmo tempo, inclusive em background

- **Severidade:** Alta · **Esforço:** M · **Confiança:** Média (a contagem de players é fato; o efeito em memória e decoders exige medição)
- **Dimensão e referência:** Performance › recursos liberados de forma determinística; SO › limites de recursos. Consolida o achado equivalente de Sistema operacional.
- **Onde:** `feature/game-detail/.../GameDetailScreen.kt:375-379` (`Column` + `verticalScroll`, sem lazy), `:1414-1455` (laço sobre todos os blocos ao expandir), `:1552-1588` (`DescriptionVideoPlayer`: `ExoPlayer.Builder` em `:1565`, `prepare()` e `play()` em `:1582-1583`)
- **Evidência:**

  ```kotlin
  val exoPlayer = remember(videoUrl) { ExoPlayer.Builder(context, renderersFactory).build().apply {
      setMediaItem(MediaItem.fromUri(videoUrl)); repeatMode = REPEAT_MODE_ONE; volume = 0f; prepare(); play() } }
  DisposableEffect(videoUrl) { onDispose { exoPlayer.release() } }   // só libera ao sair da composição
  ```

- **Impacto prático:** descrições da Steam usam `<video autoplay loop>` como GIF, e jogos indie costumam ter de 5 a 15. Ao tocar em "Mostrar mais", nascem N ExoPlayers, cada um com thread, buffer e decoder próprios, todos em loop, mesmo fora da tela. As instâncias de decoder de hardware são poucas. As excedentes caem para software (CPU alta, jank, aquecimento) ou falham, deixando só o poster, o que combina com os "vídeos pretos" já corrigidos em `d4b4ab8`, `d1c7b17` e `034e717`. Sem observador de ciclo de vida, os players seguem baixando e decodificando com o app em background. Em aparelhos de entrada, é candidato a OOM ou ANR.
- **Sugestão de mitigação (decisão de abordagem no plano):**
  - autoplay só do vídeo visível, com pausa em `ON_STOP`;
  - poster com play no toque, como o `TrailerPlayer` do MediaViewer (`playWhenReady = false`);
  - um único player compartilhado.

  Em qualquer caso, `LifecycleEventObserver` pausando em `ON_STOP`.
- **Como verificar a correção:** abrir um jogo com vários vídeos e expandir. `adb shell dumpsys media.codec` deve mostrar no máximo 1 codec ativo, e a CPU do processo em background deve ficar perto de 0%.
- **Status:** Aberto

#### PRF-002 — Refresh da Minha Lista: N requisições sequenciais e re-parse da lista inteira na main thread

- **Severidade:** Alta · **Esforço:** M · **Confiança:** Média (o padrão de chamadas é fato; o tempo depende do tamanho da lista)
- **Dimensão e referência:** Performance › "Sem N+1", "operações em massa com bulk update"
- **Onde:** `feature/my-list/.../MyListViewModel.kt:343-350` (um `getAllTimeLow` por jogo, em sequência), `:337-367` (gravações jogo a jogo), `:205-231` (Flow coletado na Main, sem `flowOn`), `:120-144` (N `getGameCachedOnly` com `SELECT *`); `MyListRepositoryImpl.kt:27,116-147` (decodifica o JSON de cada linha a cada emissão)
- **Evidência:**

  ```kotlin
  idsToRefresh.forEach { gameId -> runCatching {
      val atl = gameRepository.getAllTimeLow(gameId, withWindows = false)   // 1 request por jogo
      myListRepository.saveAllTimeLow(gameId, atl)                           // 1 UPDATE → 1 emissão do Flow
  } }
  ```

- **Impacto prático:** com 60 jogos e ~300 ms de RTT, o pull-to-refresh fica cerca de 20 s girando. Isso também roda sozinho em todo `init` quando algum preço tem mais de 24h. Cada UPDATE gera uma emissão do Room, e cada emissão refaz, na Main, N decodificações de JSON, a ordenação e o matching de alertas, além de N leituras de `GameEntity` com HTML quando há loja desativada. É trabalho O(N²) e jank durante todo o refresh. O padrão em lote já existe no worker (`updateAllTimeLowBatch`).
- **Sugestão de mitigação:**
  - `getAllTimeLowBatch` com `getHistoryLow(ids = chunk)` em blocos de 50;
  - `updatePricesBatch` e `updateAllTimeLowBatch` (já existem), mais um `updateKeyshopPriceBatch` em `@Transaction`;
  - `.flowOn(Dispatchers.Default)` em `getSavedGames()`;
  - `gameDao.getByIds` ou uma projeção leve no filtro de lojas.
- **Como verificar a correção:** com 50 jogos, o refresh deve cair de dezenas de segundos para poucos. O System Trace não deve mostrar `decodeFromString` na thread `main`. O número de requisições a `historylow` deve ser `ceil(N/50)`.
- **Status:** Aberto

#### ASY-003 — Notificação postada antes de gravar o `alert_log`: alerta duplicado ao reexecutar

- **Severidade:** Média · **Esforço:** P · **Confiança:** Alta (mecanismo); Média (frequência)
- **Dimensão e referência:** Assíncrono › consumidores idempotentes; Concorrência › cancelamento propagado
- **Onde:** `core/notifications/.../PriceAlertWorker.kt:311-331` (`notifyDeals` em `:313`, `alertLogDao.insert` em `:316-330`); `runCatching` por lote em `:171`, `:241` e `:277`; `PriceAlertNotifier.kt:43,117` (não suspende)
- **Evidência:** `notifier.notifyDeals(allMatches)` (síncrono) seguido de `alertLogDao.insert(...)` (suspend).
- **Impacto prático:** quando o WorkManager para o worker (perda de rede, cota de expedited, `ProcessPhoenix.triggerRebirth`), os `runCatching` capturam a `CancellationException` e seguem em frente. A notificação sai, mas o `insert` lança, e o WorkManager reagenda. Na nova execução não há registro de dedup, e a mesma notificação toca de novo. O mesmo ocorre se o processo morrer entre `notify` e `insert`. Com `POST_NOTIFICATIONS` negada, a notificação é descartada mas o log é gravado, e o alerta conta como entregue.
- **Sugestão de mitigação:** gravar o `alert_log` antes de notificar, em `withTransaction`, e só então chamar `notifyDeals`. Relançar `CancellationException` nos lotes (ver CNF-003). Não gravar o log quando `areNotificationsEnabled()` for falso (premissa Q10).
- **Como verificar a correção:** teste instrumentado (`WorkManagerTestInitHelper`) que para o worker logo após a fase 1. O notificador falso deve ser chamado 1 vez no total das duas execuções.
- **Status:** Aberto

#### SOP-001 — `PriceMonitorService`: FGS `dataSync` sem função, nunca parada, consome a cota do worker

- **Severidade:** Média · **Esforço:** P · **Confiança:** Alta
- **Dimensão e referência:** SO › ciclo de vida e limites de recursos; restrições de FGS no Android 12, 14 e 15
- **Onde:** `core/notifications/.../PriceMonitorService.kt:15-16` (premissa declarada), `:43-46`, `:59`, `:101-111`; `app/.../MainActivity.kt:90-98` (inicia em `onStart`, sem parar em `onStop`); `SettingsViewModel.kt:276-285`
- **Evidência:** KDoc: "mantém o processo vivo ... Garante que o AlarmManager dispare no horário mesmo com o app fechado"; `if (pushEnabled) PriceMonitorService.start(this@MainActivity)`.
- **Impacto prático:**
  - A premissa é falsa: o AlarmManager entrega o `PendingIntent` com o processo morto, e o serviço não faz trabalho nenhum.
  - Ele roda em `dataSync` até o timeout de 6h e consome a cota de que o worker precisa (ASY-001). O crash de `9fbc129` veio dele.
  - Mantém uma notificação persistente e o processo vivo, gastando bateria e RAM.
- **Sugestão de mitigação:** remover o serviço, o toggle e a permissão `FOREGROUND_SERVICE_DATA_SYNC` se nada mais usar (decisão Q2). A confiabilidade do alerta passa a vir do alarme + worker + catch-up (ASY-004).
- **Como verificar a correção:** depois de abrir e fechar o app, `adb shell dumpsys activity services com.dealhunter.app` não deve listar o `PriceMonitorService`. O alarme deve disparar e o worker concluir com o processo morto (`am kill`).
- **Status:** Aberto

#### ASY-004 — Execução perdida não é recuperada (aparelho desligado, force-stop, suspensão de OEM)

- **Severidade:** Média · **Esforço:** M · **Confiança:** Alta (código); Média (frequência)
- **Dimensão e referência:** Assíncrono › "Ausência de execução gera alerta"; job retomável
- **Onde:** `core/notifications/.../PriceAlertScheduler.kt:41-69` (sempre agenda o próximo horário futuro); `NextRunCalculator.kt`; `BootReceiver.kt:38`; `DealHunterApp.kt:85-91`. O periódico legado é cancelado em `PriceAlertScheduler.kt:43`.
- **Evidência:** `if (today.isAfter(now)) today else today.plusDays(1)`; não há registro de "última execução bem-sucedida".
- **Impacto prático:** com o aparelho desligado no horário, o boot reagenda para o próximo ciclo, e a verificação do dia (ou da semana, no modo semanal) não acontece. Force-stop e a "suspensão profunda" da Samsung bloqueiam alarmes até o usuário abrir o app, e mesmo na abertura só o futuro é agendado. Não há rede de segurança nem catch-up.
- **Sugestão de mitigação:** persistir `lastSuccessfulRunAt` (ver OBS-002). Em `schedule()` (boot, update, abertura), se `now - lastSuccessfulRunAt > período + tolerância`, chamar `enqueueWorker()` na hora. Opcional: `PeriodicWorkRequest` de 24h como rede de segurança, deduplicado pelo `alert_log`.
- **Como verificar a correção:** desligar o emulador antes do horário e ligar depois: o worker deve rodar logo após o `BOOT_COMPLETED`.
- **Status:** Aberto

#### COR-007 — Dedup de 22h desalinhado da agenda: atraso suprime o alerta do dia seguinte

- **Severidade:** Média · **Esforço:** M · **Confiança:** Alta
- **Dimensão e referência:** Corretude › datas e relógio; regra de dedup (CLAUDE.md)
- **Onde:** `core/notifications/.../PriceAlertWorker.kt:38` (`DEDUP_WINDOW_MS = 22h`), `:145-153`, `:200`, `:315-330`
- **Evidência:** `alertLogDao.getRecent(System.currentTimeMillis() - DEDUP_WINDOW_MS)`; `if (priceDto.id in recentlyNotified) continue`.
- **Impacto prático:** a janela conta a partir do `sentAt` real. Com o alarme das 20:00 rodando às 23:00 por falta de rede ou por retries, o alarme das 20:00 do dia seguinte cai 21h depois e o jogo é suprimido: o alerta só volta no terceiro dia. Além disso, a dedup é só por `gameId`, então uma nova queda de preço dentro da janela (R$ 49 → R$ 19) não notifica.
- **Sugestão de mitigação (decisão Q3):** dedup por ciclo agendado, gravando a data do slot e suprimindo só no mesmo slot, e nova notificação quando `price < último currentPrice notificado` (o `alert_log` já guarda `currentPrice`). Injetar um `Clock` (TST-006).
- **Como verificar a correção:**
  - Log às 23:00 do dia D e execução às 20:00 de D+1: deve notificar.
  - Log a R$ 49 e preço atual de R$ 19 dentro do mesmo ciclo: deve notificar.
- **Status:** Aberto

#### DAD-002 — Paginação por offset sem deduplicação: chave duplicada pode derrubar a aba Deals

- **Severidade:** Média · **Esforço:** P · **Confiança:** Média
- **Dimensão e referência:** Dados › paginação consistente
- **Onde:** `core/data/.../paging/DealsPagingSource.kt:311-318` (offset + loadSize); `feature/deals/.../DealsScreen.kt:177,216` (`key = deals.itemKey { it.id }`); não há `distinctBy` no projeto
- **Evidência:** `val nextOffset = offset + params.loadSize`; `key = deals.itemKey { it.id }`.
- **Impacto prático:** o `/deals/v2` ordenado muda entre requisições, sobretudo em grandes promoções. Um item que "desce" entre a página N e a N+1 reaparece, e a `LazyColumn` lança `IllegalArgumentException: Key "…" was already used`, derrubando a tela. O deslocamento também pode pular itens. A Home já deduplica (`HomeViewModel.kt:157-158`).
- **Sugestão de mitigação:** deduplicar por `gameId` no `DealsViewModel` (`PagingData.filter` com um conjunto de IDs vistos, reiniciado a cada `Pager`).
- **Como verificar a correção:** teste com um PagingSource falso cuja página 2 repete um ID da página 1: o item deve aparecer uma vez só, sem crash.
- **Status:** Aberto

#### DAD-003 — Defaults dos DTOs escondem contrato quebrado: preço ausente vira "GRÁTIS" e melhor oferta

- **Severidade:** Média · **Esforço:** M · **Confiança:** Alta (código); Baixa (frequência)
- **Dimensão e referência:** Dados › "Respostas de terceiros validadas contra schema antes do uso" (API10:2023)
- **Onde:** `core/network/.../dto/itad/ItadCommonDto.kt:8-10` (`amount = 0.0`); `ItadDealItemDto` (`price = ItadAmountDto()`); `core/ui/.../PriceFormatter.kt:12` (`0.0 → "GRÁTIS"`); `MyListRepositoryImpl.kt:141` (`?: 0.0`); `BestOfferResolver.kt:23`; `ItadMapper.kt:27`; `coerceInputValues = true` no Json global
- **Evidência:** `data class ItadAmountDto(val amount: Double = 0.0, val amountInt: Int = 0, val currency: String = "USD")`.
- **Impacto prático:** se a ITAD omitir ou anular `price` ou `amount`, ou se o snapshot local estiver corrompido, a entrada vira "GRÁTIS", ganha `isFree`, vence o `resolveBestOffer` e é compartilhada como "por GRÁTIS". O CHANGELOG já registra o mesmo problema no `history/v2` ("0.00 por defaults silenciosos").
- **Sugestão de mitigação:** `amount: Double?` sem default, descartando a entrada no mapper quando for nulo. Usar `amountInt` (centavos) como fonte. "Grátis" só quando `amount == 0 && cut == 100`, regra que `MyListScreen.kt:483` já usa.
- **Como verificar a correção:** teste de parse com JSON sem `price` ou com `"amount": null`: a entrada deve ser descartada e a melhor oferta passa a ser a seguinte.
- **Status:** Aberto

#### COR-008 — Feed "Em alta" encerra a paginação no primeiro lote de 50 sem resultado

- **Severidade:** Média · **Esforço:** P · **Confiança:** Alta
- **Dimensão e referência:** Dados › paginação consistente entre endpoints
- **Onde:** `core/data/.../paging/PopularDealsPagingSource.kt:197-201`; o contraste é `DealsPagingSource.kt:36,311-313` (`MAX_EMPTY_PAGES = 8`). Relacionado: `GameRepositoryImpl.kt:1314,1362`, em que a Home "Populares" pula para sempre os itens após os 20 primeiros de cada lote de 100.
- **Evidência:** `nextKey = if (popular.size < POPULAR_BATCH || enriched.isEmpty()) null else page + 1`.
- **Impacto prático:** na ordenação padrão "trending", com filtro de loja (por exemplo GOG), desconto alto ou "só keyshop", basta um lote de 50 populares sem deal válido para a lista parar ou aparecer vazia ("nenhuma oferta"), mesmo havendo resultados nos lotes seguintes.
- **Sugestão de mitigação:** reproduzir o contador de páginas vazias do `DealsPagingSource`. Corrigir o salto de offset da Home.
- **Como verificar a correção:** teste com o lote 0 sem deals da GOG e o lote 1 com deals: `nextKey` não nulo na página 0 e itens na página 1.
- **Status:** Aberto

#### COR-009 — `filterToStoreLeader` compara preços de moedas diferentes

- **Severidade:** Média · **Esforço:** P · **Confiança:** Alta (código); Média (frequência)
- **Dimensão e referência:** Corretude › moeda junto com o valor
- **Onde:** `core/data/.../paging/DealsPagingSource.kt:79-111`
- **Evidência:** `getPrices(ids = gameIds, country = filter.country)` (sem `vouchers`); `minByOrNull { it.price.amount }` sem filtro de moeda; `selectedStorePrice <= cheapestOverall * 1.01`.
- **Impacto prático:** a ITAD devolve entradas em USD para lojas sem cobertura em BRL (Humble, por exemplo). US$ 19,99 vence a Steam a R$ 49,90 no `minByOrNull`, e o deal da Steam some do filtro "Steam". Sem `vouchers=true`, a comparação também difere do resto do app.
- **Sugestão de mitigação:** filtrar `price.currency.isInCurrency(deal.currency)` nos dois `minByOrNull` e passar `vouchers = true`.
- **Como verificar a correção:** teste com Steam a R$ 49,90 (BRL), Humble a 19,99 (USD) e filtro Steam: o deal da Steam deve ser mantido.
- **Status:** Aberto

#### COR-010 — Filtro de lojas por substring: `contains("ea")` marca DRMs que não são da EA

- **Severidade:** Média · **Esforço:** P · **Confiança:** Média
- **Dimensão e referência:** Corretude › comparação de texto; regra de filtro de lojas opt-out
- **Onde:** `core/data/.../util/StoreFilterUtil.kt:69` (também `:46` `contains("epic")` e `:49` `contains("origin")`)
- **Evidência:** `drmToken.contains("ea") || drmToken.contains("origin") -> ExcludedStoreKeys.EA`.
- **Impacto prático:** DRMs cujo nome contenha "ea" ("Gearbox SHiFT", "Beamdog", "Pearl Abyss") viram EA. Quem desativa a EA perde ofertas e alertas desses jogos sem motivo visível.
- **Sugestão de mitigação:** casar por token inteiro ou prefixo (`\bea\b`, `^ea app`, `^ea play`) ou por lista exata dos nomes de DRM da ITAD.
- **Como verificar a correção:** ampliar `StoreFilterUtilTest` com "Gearbox SHiFT", "Beamdog", "EA app" e "EA Play" e `disabledStores={"ea"}`: só os dois últimos devem ser bloqueados.
- **Status:** Aberto

#### COR-011 — Dinheiro em `Double` e percentual com truncamento num lugar e arredondamento em outro

- **Severidade:** Média · **Esforço:** M (pontual) / G (migrar para centavos) · **Confiança:** Alta
- **Dimensão e referência:** Corretude › "Valores monetários em decimal exato ou centavos"; "Regra de arredondamento definida"
- **Onde:**
  - **Truncamento:** `BestOfferResolver.kt:39`, `PriceAlertWorker.kt:361`, `MyListViewModel.kt:291,427`, `MyListScreen.kt:402`, `DealsPagingSource.kt:188`, `PopularDealsPagingSource.kt:280`, `GameRepositoryImpl.kt:930,1797`.
  - **Arredondamento:** `GameDetailViewModel.kt:552`.
  - **Tipos:** `Price.kt`, entidades `REAL`, JSON via `Double.toString()`.
- **Evidência:** `((1.0 - kp / regular) * 100).toInt()` contra `kotlin.math.round((1.0 - price / regular) * 100.0).toInt()`.
- **Impacto prático:** um keyshop a R$ 25,00 com preço regular de R$ 49,99 dá 49,98%. O alerta "≥ 50%" não dispara, o card mostra "-49%" e o ATL do detalhe mostra "-50%" para o mesmo par de valores. A igualdade em `Double` usada no ATL é frágil (QLD-001).
- **Sugestão de mitigação:** uma função de domínio `discountPercent(current, regular): Int` com regra única (`floor` sobre centavos, como o `cut` da ITAD). A representação em centavos fica como decisão de médio prazo no plano.
- **Como verificar a correção:** teste de borda (25.00, 49.99) com resultado idêntico no worker, no card, no BestOffer e no detalhe.
- **Status:** Aberto

#### COR-012 — Alerta de preço máximo não dispara para jogo grátis

- **Severidade:** Média · **Esforço:** P · **Confiança:** Alta (acrescentado na execução, decisão D7)
- **Dimensão e referência:** Corretude › "Casos de borda: zero, vazio, limites"
- **Onde:** `core/domain/.../usecase/CheckPriceAlertsUseCase.kt` (`AlertType.MAX_PRICE`)
- **Evidência:** a regra `price.current > 0 && price.current <= threshold` existe para ignorar dado ausente da loja (preço 0 sem oferta), mas também ignorava o jogo realmente gratuito.
- **Impacto prático:** quem configura "avisar até R$ 30" não recebia o aviso quando o jogo ficava de graça (resgate temporário), justamente a melhor oferta possível.
- **Sugestão de mitigação:** disparar quando `current == 0 && cut == 100` (grátis de verdade) e continuar ignorando `current == 0` sem corte (dado ausente). Decisão D7, opção A.
- **Como verificar a correção:** teste: jogo a R$ 0 com `cut = 100` dispara; a R$ 0 sem `cut` não.
- **Status:** Corrigido no passo 2.13 (`CheckPriceAlertsUseCase`, com teste)

#### SEG-002 — Credencial não normalizada vira header HTTP: caractere inválido derruba o app em loop

- **Severidade:** Média · **Esforço:** P · **Confiança:** Média (baseado no comportamento do OkHttp 4.x, não executado)
- **Dimensão e referência:** Segurança › OWASP A10:2025 (condições excepcionais), CWE-20, CWE-532
- **Onde:** `core/network/.../interceptor/IgdbAuthInterceptor.kt:30-36`; nenhuma normalização em `SettingsViewModel` (`onSaveIgdbCredentials`, `onTestIgdbCredentials`), `SaveApiKeyUseCase` ou `ApiKeyRepositoryImpl.kt:48-55`; destino do log em `CrashReporter.kt:130-134`
- **Evidência:** `.header("Client-ID", clientId).header("Authorization", "Bearer $token")` com o valor cru.
- **Impacto prático:** o OkHttp rejeita headers com caracteres fora de `\t`/`0x20–0x7E` (espaço não separável ou caractere invisível vindos do copiar e colar) lançando `IllegalArgumentException`. Dentro de um interceptor numa chamada assíncrona, isso derruba o processo. Como a credencial já foi persistida ao "Testar", toda chamada IGDB/Twitch passa a derrubar o app até o usuário corrigir em Configurações. O crash log, que a UI convida a compartilhar, inclui o Client-ID.
- **Sugestão de mitigação:** `trim()` e validação do conjunto de caracteres na entrada, com erro no card. Nos interceptors, capturar `IllegalArgumentException` e relançar como `IOException`.
- **Como verificar a correção:** teste com MockWebServer e Client-ID `"abc "`: a chamada deve falhar com `IOException`, sem crash.
- **Status:** Aberto

#### SEG-003 — "Testar" chave troca a chave global e, se cancelado, deixa a candidata gravada

- **Severidade:** Média · **Esforço:** P · **Confiança:** Alta
- **Dimensão e referência:** Segurança › gestão de credenciais (ASVS V13), CWE-841; Concorrência › check-then-act. Consolida o achado equivalente de Concorrência.
- **Onde:** `core/data/.../repository/ApiKeyRepositoryImpl.kt:26-40` (ITAD), `:61-83` (IGDB; só restaura se havia as duas credenciais anteriores, `:78`), `:95-108` (gg.deals); chamado por `SettingsViewModel.kt:189-233`
- **Evidência:**

  ```kotlin
  apiKeyDataStore.saveItadKey(key)                         // candidata passa a valer para TODAS as requisições
  return try { itadApiService.searchGames("a", results = 1); true }
  catch (e: Exception) {                                    // também captura CancellationException
      if (previousKey != null) apiKeyDataStore.saveItadKey(previousKey) else apiKeyDataStore.clearItadKey(); false }
  ```

- **Impacto prático:**
  - Ao tocar em "Testar" e sair da tela antes da resposta, o `viewModelScope` é cancelado e a restauração (`withContext(IO)`) lança na hora. A chave válida anterior é perdida e a candidata não testada fica salva, o que derruba o app inteiro com 401, já que a ITAD é obrigatória.
  - No IGDB, credenciais inválidas na primeira configuração ficam salvas.
  - Durante o teste, o worker e as telas usam a chave candidata.
  - Um timeout de rede é reportado como "chave inválida".
- **Sugestão de mitigação:** validar sem tocar no armazenamento, enviando a chave candidata explicitamente na requisição de teste (parâmetro ou cliente derivado sem o interceptor), e persistir só no "Salvar" (premissa Q5). Distinguir 401/403 ("inválida") de `IOException` ("não foi possível validar").
- **Como verificar a correção:** teste do repositório com serviço que suspende: cancelar o job e conferir que a chave anterior continua intacta.
- **Status:** Aberto

#### SEG-004 — Recuperação do EncryptedSharedPreferences apaga as chaves em qualquer erro e cai para texto puro

- **Severidade:** Média · **Esforço:** M · **Confiança:** Alta
- **Dimensão e referência:** Segurança › MASVS-STORAGE-1, CWE-312, CWE-636 (falha não segura); Confiabilidade › falha segura. Consolida o achado equivalente de Confiabilidade.
- **Onde:** `core/data/.../datastore/ApiKeyDataStore.kt:132-137` e `:154-167`; a lacuna é reconhecida em `docs/seguranca/SEGURANCA.md:66-78`
- **Evidência:**

  ```kotlin
  private fun createEncryptedPrefs() = try { buildEncryptedPrefs() } catch (e: Exception) { recoverEncryptedPrefs() }
  // recover: deleteSharedPreferences(...) e, se falhar de novo, getSharedPreferences(PREFS_FILE_NAME + "_plain", ...)
  ```

- **Impacto prático:**
  - Uma falha momentânea do AndroidKeyStore, conhecida em alguns OEMs e provável no cold start disparado pelo alarme, apaga em silêncio todas as chaves, inclusive a ITAD obrigatória.
  - Se a recriação também falhar, as novas chaves vão para `dealhunter_api_keys_plain.xml` em texto claro.
  - Na execução seguinte, com o Keystore normal, o app lê o arquivo cifrado vazio: a chave "some" de novo e a cópia em claro fica no disco para sempre.
- **Sugestão de mitigação:** apagar só em corrupção real (`AEADBadTagException`, `InvalidProtocolBufferException`, `GeneralSecurityException` de keyset) e tentar de novo em erros transitórios. Eliminar o fallback em texto puro, mantendo as chaves em memória com aviso na UI, ou migrar e apagar o `_plain` quando o armazenamento cifrado voltar. Fazer junto com SEG-009.
- **Como verificar a correção:** teste com fábrica injetável que lança `KeyStoreException` na 1ª tentativa e funciona na 2ª: a chave deve persistir. Nenhum `_plain` deve ser criado.
- **Status:** Aberto

#### RED-001 — Backoff de 429 com `Thread.sleep` no interceptor, incompatível com o `callTimeout`

- **Severidade:** Média · **Esforço:** M · **Confiança:** Alta
- **Dimensão e referência:** Redes › orçamento de retries e deadline propagado; Concorrência › nada bloqueante no runtime. Consolida o achado equivalente de Concorrência.
- **Onde:** `core/network/.../interceptor/RateLimitInterceptor.kt:28-50` (`sleep` em `:42`); `NetworkModule.kt:48,65` (`callTimeout` 30 s); aplicado em ITAD (`:101`), Steam Store (`:258`) e GG.deals (`:297`)
- **Evidência:** `val clamped = baseDelay.coerceAtMost(MAX_DELAY_MS) /* 30 s */; Thread.sleep(delayMs); response = chain.proceed(...)`.
- **Impacto prático:**
  - Com `Retry-After` de ~25 s ou mais, a thread dorme até 30,5 s, mas o `callTimeout` já cancelou a chamada: honrar o `Retry-After` nunca funciona, e o usuário espera 30 s pelo erro.
  - O `sleep` não reage a `call.cancel()`.
  - Com o limite padrão de 5 requisições por host, cinco chamadas ITAD em backoff bloqueiam todas as outras (paginação, detalhe, worker) e o app parece travado.
- **Sugestão de mitigação:** limitar a espera ao orçamento restante (no máximo 2 retries curtos de 1 a 4 s) e devolver o 429 na hora quando `Retry-After` passar do orçamento, deixando a decisão para a camada de app. Checar `call().isCanceled()`. Alternativa: retry em coroutine (`delay`) no repositório.
- **Como verificar a correção:** MockWebServer com 429 e `Retry-After: 60`: a chamada deve falhar em menos de 1 s. Seis requisições em 429 mais uma em 200: a sétima não pode esperar o `sleep` das outras.
- **Status:** Aberto

#### CNF-001 — Detalhe do jogo sem cache e sem rede fica vazio, sem erro nem "Tentar novamente"

- **Severidade:** Média · **Esforço:** P · **Confiança:** Alta
- **Dimensão e referência:** Confiabilidade › erros esperados modelados explicitamente
- **Onde:** `core/data/.../repository/GameRepositoryImpl.kt:331-334`; `feature/game-detail/.../GameDetailViewModel.kt:330,351-361`; `GameDetailScreen.kt:271-290`
- **Evidência:** `catch (e: Exception) { Timber.e(...); cached?.toDomain() }` devolve null, e a tela só mostra retry em `uiState.error != null && uiState.game == null`.
- **Impacto prático:** abrir um jogo que ainda não está no Room (vindo de Deals, Busca, Grátis ou de um deep link) com rede instável mostra a tela "Detalhes" vazia, sem mensagem útil e sem botão de retry. O usuário precisa sair e entrar.
- **Sugestão de mitigação:** `getGame` devolve `Result` (ou lança) quando não há cache, e o ViewModel trata `game == null` como `error`, o que ativa o botão existente.
- **Como verificar a correção:** teste do ViewModel com repositório falso que falha e cache vazio: `uiState.error != null`.
- **Status:** Aberto

#### CNF-002 — DataStore sem `corruptionHandler` e tema coletado sem `catch`: crash em loop na abertura

- **Severidade:** Média · **Esforço:** P · **Confiança:** Alta (mecanismo); Baixa (probabilidade de corrupção)
- **Dimensão e referência:** Confiabilidade › nenhuma exceção não tratada; SO › disco cheio
- **Onde:** `UserPreferencesDataStore.kt:19`, `NotificationConfigDataStore.kt:19` e `PriceAlertPreferences.kt:21` (sem `ReplaceFileCorruptionHandler`); `app/.../MainActivity.kt:109` (coleta do tema sem `catch`); escritas sem tratamento em `SettingsViewModel.kt:179-349`, `MyListViewModel.kt:391,405` e `DealsViewModel.kt:169`; `DealsViewModel.kt:72` (`ViewMode.valueOf` dentro do `collect`)
- **Evidência:** `by preferencesDataStore(name = "user_preferences")`, sem `corruptionHandler`.
- **Impacto prático:**
  - O commit `2348978` protegeu o `onStart`, mas a coleta do tema (`4aa8ec0`) ficou desprotegida. Uma `CorruptionException` ou `IOException` em `user_preferences` derruba o app no primeiro frame de toda abertura.
  - Escritas com disco cheio derrubam o app.
  - Um valor de enum renomeado derruba a aba Deals.
- **Sugestão de mitigação:** `ReplaceFileCorruptionHandler { emptyPreferences() }` nos 3 DataStores; `.catch { emit(false) }` no flow do tema; helper `launchSafe` para as escritas; `runCatching` no `valueOf`.
- **Como verificar a correção:** com bytes inválidos em `user_preferences.preferences_pb` (via `run-as`), o app deve abrir com os valores padrão.
- **Status:** Aberto

#### CNF-003 — `CancellationException` engolida de forma sistemática por `runCatching`/`catch (Exception)`

- **Severidade:** Média · **Esforço:** M · **Confiança:** Alta
- **Dimensão e referência:** Concorrência › cancelamento propagado; Confiabilidade › nenhum catch que engole erro
- **Onde:** 174 `runCatching` e 54 `catch (e: Exception)` em código `main`; só `ApiKeyProviderImpl.kt:40-46` e `HomeViewModel.kt:171-181` relançam. Efeitos concretos em ASY-003 e SEG-003, mais `GameDetailViewModel.kt:378-381`, `GameRepositoryImpl.kt:1548-1590,1753-1790`, `MyListViewModel.kt:316-369` e `HltbEndpointResolver.kt:284`. A seção "Error Handling Patterns" do `CLAUDE.md` institucionaliza o padrão.
- **Evidência:** `} catch (e: Exception) { _uiState.update { it.copy(error = e.message ?: "Erro ao carregar") } }`.
- **Impacto prático:**
  - Laços com `runCatching` por item seguem iterando depois do cancelamento e poluem o diagnóstico com "erros" falsos.
  - Os `catch` de ViewModel gravam "Job was cancelled" como erro, a mesma classe de bug que o `HomeViewModel` já precisou corrigir.
  - É a causa raiz de ASY-003 e SEG-003.
- **Sugestão de mitigação:** helper `suspendRunCatching` que relança `CancellationException` (o modelo já existe em `ApiKeyProviderImpl.safeFirst`), substituindo os usos em caminhos `suspend`; atualizar o `CLAUDE.md`; ativar `TooGenericExceptionCaught`/`SwallowedException` no detekt com allowlist.
- **Como verificar a correção:** testes de cancelamento em ASY-003 e SEG-003. Nenhum `runCatching {` puro em função `suspend`.
- **Status:** Aberto

#### PRF-003 — N+1 no Room (`SELECT *` com HTML) e chamadas de rede sequenciais nos enriquecimentos

- **Severidade:** Média · **Esforço:** P · **Confiança:** Alta
- **Dimensão e referência:** Performance › "Sem N+1", "Projeção só das colunas necessárias"
- **Onde:** `GameRepositoryImpl.kt:1555-1562` (`getById` por jogo), `:1565-1570` (`getGameInfo` sequencial e sem teto), `:1763-1786` (`getById` **duas vezes** por deal em toda carga da Home), `:1641-1646`; `PriceAlertWorker.kt:128` (entidade inteira só para ler `publisher`)
- **Evidência:** `for (gameId in gameIds) { val steamAppId = runCatching { gameDao.getById(gameId) }.getOrNull()?.steamAppId`.
- **Impacto prático:** `GameEntity` carrega o HTML do `detailed_description` (dezenas de KB) e vários JSONs. Ler isso 2×N vezes só para obter `steamAppId` gasta I/O e memória em toda carga da Home, e jogos sem `steamAppId` em cache somam um RTT inteiro cada um ao refresh da Minha Lista.
- **Sugestão de mitigação:** `gameDao.getByIds(ids)` uma vez só (padrão já usado em `DealsPagingSource.kt:128-134`) e uma projeção leve `SELECT id, steamAppId, coverUrl, publisher`. Paralelizar os `getGameInfo` com o `coverSemaphore`.
- **Como verificar a correção:** com o `setQueryCallback` do Room em debug, deve haver 1 consulta a `games` por enriquecimento em vez de 2N.
- **Status:** Aberto

#### PRF-004 — Mesmo `appdetails` da Steam pedido até 5 vezes por abertura; cache ignorado para alguns jogos

- **Severidade:** Média · **Esforço:** M · **Confiança:** Alta (padrão de chamadas); Média (latência)
- **Dimensão e referência:** Performance › cache com TTL; reaproveitar respostas idênticas
- **Onde:** `GameRepositoryImpl.kt:183-225` (no cache hit válido, refaz `getAppDetails` se `minimumRequirements`, `description`, `shortDescription` estiverem vazios ou `steamCategories == "[]"`), mais `:476`, `:706`, `:817`, `:982` e `:1121` (mesmo endpoint, mesmo `appId`, mesma abertura)
- **Evidência:** `if ((cached.shortDescription.isEmpty() || ... || cached.steamCategories == "[]") && cached.steamAppId != null) { return runCatching { steamStoreApiService.getAppDetails(...)`.
- **Impacto prático:** jogos que legitimamente não têm requisitos nem categorias (a Steam devolve `[]`) esperam um round-trip extra à Steam a cada abertura (300 a 800 ms em 4G). As 4 ou 5 chamadas paralelas ao mesmo `appdetails` gastam o limite de taxa da Steam Store, e o 429 resultante aciona RED-001.
- **Sugestão de mitigação:** marcar `steamEnrichedAt` e repetir só após o TTL. Memoizar `getAppDetails(appId, language)` por alguns minutos (mapa + `Mutex` ou `Deferred` compartilhado).
- **Como verificar a correção:** abrir duas vezes o detalhe de um jogo sem requisitos: 0 chamadas a `appdetails` na segunda abertura e no máximo 2 na primeira (uma por idioma).
- **Status:** Aberto

#### PRF-005 — `SubcomposeAsyncImage` em itens de listas lazy

- **Severidade:** Média · **Esforço:** P · **Confiança:** Média (recomendação explícita do Coil, sem medição)
- **Dimensão e referência:** Frontend › listas longas virtualizadas; documentação do Coil ("subcomposition ... may not be suitable for ... LazyList")
- **Onde:** `core/ui/.../components/GameCard.kt:62` (Deals, Busca, Home); `feature/game-detail/.../components/AchievementsBottomSheet.kt:238` (centenas de conquistas); `feature/home/.../HeroCarousel.kt:128`
- **Evidência:** `SubcomposeAsyncImage(model = ..., loading = { Box(...) }, error = { Box(...) { Icon(...) } })`.
- **Impacto prático:** cada card do feed paginado paga uma subcomposição extra na composição e na reciclagem, o que aumenta o tempo de frame no fling da grade de 2 colunas e na lista de conquistas.
- **Sugestão de mitigação:** `AsyncImage(placeholder = ColorPainter(...), error = rememberVectorPainter(Icons.Default.BrokenImage))`, padrão já usado em `GameDetailScreen.kt:905-925`.
- **Como verificar a correção:** Macrobenchmark `FrameTimingMetric` num fling da grade de Deals (p90/p99), antes e depois.
- **Status:** Aberto

#### FRT-001 — Botão "Configurar agora" da aba Deals não faz nada

- **Severidade:** Média · **Esforço:** P · **Confiança:** Alta
- **Dimensão e referência:** Frontend › estados de carregamento, vazio e erro tratados em toda tela
- **Onde:** `feature/deals/.../DealsScreen.kt:94-99`; `DealsScreen` não recebe callback de navegação (`:52-56`)
- **Evidência:** `ApiKeyLockedState(apiName = "ITAD", onConfigureClick = {}, ...)`.
- **Impacto prático:** na primeira instalação, sem a chave ITAD (obrigatória), o botão principal da aba Deals não responde. A Home faz certo (`HomeScreen.kt:200`).
- **Sugestão de mitigação:** `onNavigateToSettings` em `DealsScreen`, ligado em `NavGraph.kt` à rota `settings/api-keys` (`NavGraph.kt:192`).
- **Como verificar a correção:** instalação limpa → Deals → "Configurar agora" abre as chaves. Teste Compose verificando o callback.
- **Status:** Aberto

#### FRT-002 — TalkBack: imagens clicáveis sem rótulo, sem semântica, alerta só por toque longo

- **Severidade:** Média · **Esforço:** M · **Confiança:** Alta
- **Dimensão e referência:** Frontend › acessibilidade (WCAG 2.2: 1.1.1, 4.1.2, 2.5.1)
- **Onde:**
  - Imagens clicáveis com `contentDescription = null` em `GameDetailScreen.kt:397,401,902,912,1437,1445`.
  - 0 ocorrências de `semantics`, `Role.`, `onClickLabel`, `stateDescription` ou `heading()` no app.
  - Linhas expansíveis sem papel nem estado: `GameDetailScreen.kt:507,1495`, `SettingsScreen.kt:415`.
  - Alerta por jogo só por toque longo, sem rótulo: `MyListScreen.kt:415-418`.
  - `SectionTitle` (`GameDetailScreen.kt:2459`) não é cabeçalho.
- **Evidência:** `.combinedClickable(onClick = onClick, onLongClick = onAlertClick)`, sem `onLongClickLabel`.
- **Impacto prático:** com leitor de tela, o detalhe tem vários "botões" sem nome. A configuração de alerta por jogo, recurso central da Minha Lista, fica atrás de um gesto que nem quem enxerga descobre.
- **Sugestão de mitigação:** rótulos nas imagens; `onClickLabel` e `role`; `stateDescription` nas linhas expansíveis; `onLongClickLabel` **e** um `IconButton` visível de alerta no card; `semantics { heading() }` nos títulos.
- **Como verificar a correção:** Accessibility Scanner no detalhe e na Minha Lista sem avisos de "Item label", e um percurso com TalkBack.
- **Status:** Aberto

#### FRT-003 — Áudio do trailer continua em background e ignora o foco de áudio

- **Severidade:** Média · **Esforço:** P · **Confiança:** Média (confirmar no aparelho)
- **Dimensão e referência:** Frontend › comportamento no ciclo de vida do sistema
- **Onde:** `feature/media-viewer/.../MediaViewerScreen.kt:300-319`
- **Evidência:** o player pausa só ao trocar de página (`LaunchedEffect(isActive)`); não há `ON_STOP` nem `setAudioAttributes(..., handleAudioFocus = true)`.
- **Impacto prático:** o trailer continua tocando ao apertar Home ou receber uma ligação e toca por cima de outro app de música.
- **Sugestão de mitigação:** `setAudioAttributes(USAGE_MEDIA, handleAudioFocus = true)`, `setHandleAudioBecomingNoisy(true)` e um `LifecycleEventObserver` com `pause()` em `ON_STOP`, o mesmo observador de PRF-001.
- **Como verificar a correção:** tocar o trailer e apertar Home (para); tocar música e depois o trailer (a música pausa).
- **Status:** Aberto

#### FRT-004 — Telas de erro mostram a mensagem técnica crua da exceção, em inglês

- **Severidade:** Média · **Esforço:** P · **Confiança:** Alta
- **Dimensão e referência:** Frontend › estados de erro; comportamento offline
- **Onde:** `DealsScreen.kt:131`; `HomeViewModel.kt:180`; `GameDetailViewModel.kt:380`; `MyListViewModel.kt:212`; `FreeGamesViewModel.kt:69,83`; renderizadas por `core/ui/.../ErrorState.kt:43-55`
- **Evidência:** `UiState.Error(e.message ?: "Erro")`.
- **Impacto prático:** sem rede, o usuário lê `Unable to resolve host "api.isthereanydeal.com"`. Com a chave revogada, lê `HTTP 401` e não recebe nenhum caminho para Configurações, porque o estado `Locked` da Home só cobre a chave ausente.
- **Sugestão de mitigação:** mapeador único `Throwable.toUserMessage()` em `core/ui`, cobrindo sem conexão, timeout, 401/403 (vira `Locked` com "Revisar chave") e 429.
- **Como verificar a correção:** em modo avião, mensagem em pt-BR. Com chave inválida, ação que leva à configuração da chave. Teste unitário do mapeador.
- **Status:** Aberto

#### FRT-005 — Textos secundários com contraste abaixo de 4,5:1

- **Severidade:** Média · **Esforço:** P · **Confiança:** Alta (razões calculadas pela fórmula WCAG a partir de `Color.kt`)
- **Dimensão e referência:** Frontend › contraste (WCAG 2.2 1.4.3)
- **Onde:**
  - `GameDetailScreen.kt:2021` (preço "De"): 2,81:1.
  - `GameDetailScreen.kt:862`: 3,33:1.
  - `GameDetailScreen.kt:1972`: 3,93:1.
  - `GameDetailScreen.kt:1143`: 2,77:1.
  - `GameDetailScreen.kt:2187`: 3,13:1.
  - `MyListScreen.kt:556` ("· desatualizado") e `:589`: 2,39:1.
  - `GameDetailScreen.kt:737` ("Erro ao carregar preços"): 3,44:1.
- **Evidência:** `color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.35f)`.
- **Impacto prático:** o aviso "desatualizado" (o preço pode estar errado) e a mensagem de erro de preços ficam quase ilegíveis ao sol ou para quem tem baixa visão. Os pares principais estão bons (primário 12,2:1).
- **Sugestão de mitigação:** tokens `TextSecondary` com α ≥ 0,55 (5,4:1) e `onSurfaceVariant` sem alpha sobre `SurfaceVariant` (5,6:1), proibindo `copy(alpha < 0.55f)` em `Text`.
- **Como verificar a correção:** Accessibility Scanner ("Text contrast") e um novo cálculo das razões.
- **Status:** Aberto

#### TST-003 — Vinte migrações Room sem nenhum teste (`room-testing` declarado e não usado)

- **Severidade:** Média · **Esforço:** M · **Confiança:** Alta
- **Dimensão e referência:** Testes › migrações de banco testadas no pipeline
- **Onde:** `core/data/.../di/DatabaseModule.kt:30-201` (~20 `Migration`); `gradle/libs.versions.toml` (`room-testing`); `core/data/build.gradle.kts:28-31` (comentário "alimenta MigrationTestHelper") e `:54-56`; schemas exportados só de 9 a 21
- **Evidência:** nenhum `MigrationTestHelper` nem `androidTestImplementation(libs.room.testing)` no repositório.
- **Impacto prático:** uma migração errada faz o app fechar na abertura logo após a atualização. DAD-001 mostra que isso já aconteceu na cadeia 1→3. As migrações 9→21 batem com os schemas hoje, mas nada impede a próxima de quebrar.
- **Sugestão de mitigação:** `core/data/src/androidTest/.../MigrationTest.kt` com `MigrationTestHelper`, um teste por salto a partir do 9 e um encadeado 9→21 (expondo `ALL_MIGRATIONS`), mais um teste específico para o caso de DAD-001.
- **Como verificar a correção:** `./gradlew :core:data:connectedDebugAndroidTest` passa, e remover de propósito um `DEFAULT` de uma migração faz o teste falhar.
- **Status:** Aberto

#### TST-004 — PagingSources e `GameRepositoryImpl` (~2.600 linhas com fallback) sem testes

- **Severidade:** Média · **Esforço:** M · **Confiança:** Alta
- **Dimensão e referência:** Testes › serviços com dublês; caminhos de erro e de fallback
- **Onde:** `DealsPagingSource.kt` (chave empacotada em `:38-46`, `MAX_EMPTY_PAGES` em `:311-313`, `filterToStoreLeader` em `:73-113`, keyshop em `:115-198`); `PopularDealsPagingSource.kt`; `GameRepositoryImpl.kt:167-335` (cache, TTL, fallback). Só existe `GameSearchMergeTest.kt` (30 linhas).
- **Evidência:** o MockK já está no classpath de teste de `core/data` (`build.gradle.kts:55`), mas só os repositórios satélite têm testes.
- **Impacto prático:** o feed com filtro e o detalhe concentram os bugs recentes (o último commit corrige DLCs e pacotes). COR-001, COR-008 e COR-009 estão todos aqui e são verificados apenas manualmente.
- **Sugestão de mitigação:**
  - **PagingSources** (MockK + `PagingSource.load(LoadParams.Refresh(...))`): 8 páginas vazias, filtro com tolerância de 1%, keyshop em USD.
  - **`GameRepositoryImpl`**: cache válido sem rede, `IOException` devolvendo o cache, `cachedAt = 0` forçando busca.
- **Como verificar a correção:** os testes falham quando `MAX_EMPTY_PAGES`, a tolerância ou o `catch` de `getGame` são alterados.
- **Status:** Aberto

#### TST-005 — Nenhum teste de ViewModel nem de UI Compose

- **Severidade:** Média · **Esforço:** G · **Confiança:** Alta
- **Dimensão e referência:** Testes › estratégia (fluxos críticos, caminhos de erro)
- **Onde:** nenhum `feature/*/build.gradle.kts` declara `testImplementation`; `app/src/androidTest` só tem o template; Jupiter e Turbine declarados e sem uso; `docs/operacao/TESTES.md` desatualizado ("1 arquivo de teste")
- **Evidência:** 17 arquivos de teste, todos em `core/data`, `core/network` e `core/ui`; nenhum em `core/domain`, `core/notifications` ou nos 12 módulos de feature.
- **Impacto prático:** os ViewModels concentram regras visíveis (ordenação, filtro e matching da Minha Lista, estados da Home, `loadAll` do detalhe). FRT-001 e o refresh preso de PRF-002 são exatamente o tipo de defeito que esses testes pegariam.
- **Sugestão de mitigação:** começar por `MyListViewModel`, `HomeViewModel` e `GameDetailViewModel`, com `kotlinx-coroutines-test`, Turbine e fakes das interfaces de domínio. Um teste Compose por estado de `ErrorState` e `ApiKeyLockedState`. Atualizar `TESTES.md` e remover o Jupiter se não for adotado. Depende de ARQ-001, porque `UserPreferencesDataStore` não tem interface.
- **Como verificar a correção:** `testDebugUnitTest` lista testes em `feature/my-list`, `home` e `game-detail`.
- **Status:** Aberto

#### OBS-001 — Release sem nenhum log; crashes só num arquivo local que depende do usuário

- **Severidade:** Média · **Esforço:** M · **Confiança:** Alta
- **Dimensão e referência:** Observabilidade › "onde está falhando e por quê, sem deploy novo"
- **Onde:** `app/.../DealHunterApp.kt:77-80` (`Timber.plant` só em debug); `core/data/.../diagnostics/CrashReporter.kt:30-37` (só `UncaughtExceptionHandler`)
- **Evidência:** `if (BuildConfig.DEBUG) { Timber.plant(Timber.DebugTree()) }`, ou seja, nenhuma árvore em release.
- **Impacto prático:** os 108 `Timber.e/w` (ITAD 401, parse quebrado após mudança de API, Steam 429) não deixam rastro em release. O `CrashReporter` não captura ANR nem crash nativo (ExoPlayer/MediaCodec) e só chega ao desenvolvedor se o usuário compartilhar. Para um app pessoal, a captura local é um meio-termo razoável, por isso Média.
- **Sugestão de mitigação (decisão de abordagem no plano):** recomendado um buffer circular local de W/E (sem chaves nos argumentos), anexado ao "Compartilhar diagnóstico", mais ANRs e crashes nativos via `getHistoricalProcessExitReasons()` (API 30+). Alternativas: Crashlytics ou Sentry, com consentimento.
- **Como verificar a correção:** num build release, forçar um 401 e ver a entrada no diagnóstico. Provocar um ANR de teste e vê-lo registrado no próximo start.
- **Status:** Aberto

#### OBS-002 — Não há como saber que os alertas de preço pararam de funcionar

- **Severidade:** Média · **Esforço:** P · **Confiança:** Alta
- **Dimensão e referência:** Observabilidade › falhas de negócio que "retornam 200"; métricas de negócio
- **Onde:** `PriceAlertWorker.kt:104-107`, `:171/230`, `:241/266`, `:277/307`, `:336-337`; nenhuma ocorrência de `lastRun`, `lastSuccess` ou `WorkInfo` no projeto
- **Evidência:** falhas por lote só vão para o Timber (invisível em release, OBS-001), e a execução termina em `Result.success()`.
- **Impacto prático:** se a chave expira, a API muda ou o alarme exato é revogado, o worker segue "concluindo com sucesso" ou nem roda, e o usuário confia num aviso que não vem. É o modo de falha mais caro para a proposta do app.
- **Sugestão de mitigação:** persistir `lastRunAt`, `lastOutcome` (OK, PARTIAL n/m, FAILED com motivo), `gamesChecked` e `matchesFound`, e exibir em Configurações > Notificações, com destaque se `lastRunAt` passar de 2× o intervalo. O mesmo registro alimenta o catch-up de ASY-004 e o retry de ASY-002.
- **Como verificar a correção:** com chave inválida e o worker disparado, Configurações mostra "Falhou: 401" com data. Com a chave válida, OK e as contagens.
- **Status:** Aberto

#### ARQ-001 — Features dependem de classes concretas de `core:data` e `core:notifications`

- **Severidade:** Média · **Esforço:** M · **Confiança:** Alta
- **Dimensão e referência:** Arquitetura › regra de dependência, DIP; `CLAUDE.md` (`feature → core/domain ← core/data`)
- **Onde:**
  - `UserPreferencesDataStore` (classe concreta) em `HomeViewModel.kt:32`, `DealsViewModel.kt:41`, `MyListViewModel.kt:72`, `GameDetailViewModel.kt:100` e `SettingsViewModel.kt:81`.
  - `StoreFilterUtil` (`core:data`) usado nas features, inclusive por nome totalmente qualificado em `GameDetailViewModel.kt:171,179,340,345`.
  - `SettingsViewModel.kt:7-19`: 11 dependências de `core:data` e `core:notifications`.
  - `SettingsScreen.kt:62,549`: lê `CrashReporter` direto da UI.
  - `feature/search` e `feature/free-games` declaram `core:data` sem usar.
  - `core/data/build.gradle.kts`: `api(project(":core:network"))`.
- **Evidência:** `val filteredPrices = com.dealhunter.app.core.data.util.applyPublisherInferenceToPrices(` (GameDetailViewModel.kt:340).
- **Impacto prático:** os ViewModels não são testáveis sem `Context` e DataStore reais, o que explica a ausência de testes em `feature/*` (TST-005). Mudanças em `core:data` recompilam 7 features, e não há teste de arquitetura que impeça novos atalhos. Nenhuma entidade Room nem DTO chega às features (ponto positivo).
- **Sugestão de mitigação:**
  - Interface `UserPreferencesRepository` em `core:domain`, com `@Binds` no `RepositoryModule`.
  - Mover `StoreFilterUtil` (funções puras) para `core:domain`.
  - Interfaces de domínio para agendamento e diagnóstico.
  - `implementation` no lugar de `api` em `core:data`.
  - Remover `core:data` de `search` e `free-games`.

  O modelo já existe no projeto: `ApiKeyProvider`.
- **Como verificar a correção:** `grep -rn "core\.data\.\|core\.notifications\." feature/*/src` vazio. Opcional: teste de arquitetura com Konsist.
- **Status:** Aberto

#### ARQ-002 — `PriceAlertWorker` funciona como segundo repositório da Minha Lista, com formato JSON próprio

- **Severidade:** Média · **Esforço:** M · **Confiança:** Alta
- **Dimensão e referência:** Arquitetura › camadas e Repository; Qualidade › duplicação de formato de persistência
- **Onde:** `PriceAlertWorker.kt:12-29` (importa DAOs, entidades, `ItadApiService` e `ItadMapper`); serialização em `:374-389`, igual a `MyListRepositoryImpl.kt:44-60` e `:155-170`; JSON de ATL em `PriceAlertWorker.kt:292-300` e `MyListRepositoryImpl.kt:172-182`
- **Evidência:** `git log -S '"voucher" to'`: o campo `voucher` entrou no repositório em `1fda4f1` e só chegou ao worker em `ccf85b0`. Nesse intervalo, cada execução do alarme apagava os cupons do snapshot.
- **Impacto prático:** o formato da coluna `saved_games.prices` é definido em 3 lugares de 2 módulos, e esquecer um deles ao adicionar um campo causa perda silenciosa de dado a cada execução do worker. A filtragem também diverge entre o worker e o refresh da tela.
- **Sugestão de mitigação:** o worker passa a usar `MyListRepository` (com `savePriceSnapshotsBatch`) e `GameRepository.getGamePricesBatch`, com um único serializador `@Serializable PriceJson`. A regra de "quais preços valem para alerta" vai para o domínio (QLD-001).
- **Como verificar a correção:** `grep -rn '"storeName" to' core` com uma única ocorrência; `core/notifications` sem imports de DAO; teste de ida e volta de `Price`.
- **Status:** Aberto

#### ARQ-003 — Use cases só repassam; regras vivem em ViewModels, Screens, Worker e PagingSources

- **Severidade:** Média · **Esforço:** G · **Confiança:** Alta
- **Dimensão e referência:** Arquitetura › "caso de uso orquestra"; sinais de camadas que só repassam
- **Onde:**
  - **Use cases que só repassam:** `GetDealsUseCase.kt:15`, `GetStoresUseCase.kt:12`, `SaveApiKeyUseCase.kt:13-20`, `CheckApiKeyUseCase.kt:13-16`. `SettingsViewModel.kt:71-73` injeta o use case e o repositório que ele embrulha. `SearchGamesUseCase` não é usado.
  - **Regras fora do domínio:** janelas de ATL (`GameDetailViewModel.kt:535-588`); ordenação (`MyListViewModel.kt:408-454`); refresh com TTL (`MyListViewModel.kt:316-369`); filtro de lojas em três camadas diferentes; parser de HTML (`GameDetailScreen.kt:1230`).
- **Evidência:** quem chama `getGamePrices` precisa lembrar de aplicar `applyPublisherInferenceToPrices` depois (dois pontos no detalhe, um na Minha Lista, um no worker), e esquecer não dá erro de compilação.
- **Impacto prático:** com as regras espalhadas e sem testes, cada mudança de preço é verificada manualmente nas 4 telas.
- **Sugestão de mitigação:** use cases só onde há regra (premissa Q9; descartados o "use case obrigatório para tudo", desproporcional para um desenvolvedor, e o status quo): `GetGameOffersUseCase`, `GetBestOfferUseCase` (QLD-001), `RefreshSavedGamePricesUseCase` (compartilhado com o worker) e `SortSavedGamesUseCase`. Remover os use cases de repasse e mover o parser para `DescriptionParser.kt`.
- **Como verificar a correção:** `core/domain/src/test` com as regras movidas; nenhum ViewModel calculando `cut` ou `regular`.
- **Status:** Aberto

#### QLD-002 — Pipeline de deals triplicado (repositório + 2 PagingSources); correções chegam a uma cópia só

- **Severidade:** Média · **Esforço:** M · **Confiança:** Alta
- **Dimensão e referência:** Qualidade › duplicação, shotgun surgery
- **Onde:**
  - Keyshop: `DealsPagingSource.kt:115-198`, `PopularDealsPagingSource.kt:208-289`, `GameRepositoryImpl.kt:1752-1812`.
  - HOT/ATL pós-voucher: `DealsPagingSource.kt:208-230`, `PopularDealsPagingSource.kt:291-321`, `GameRepositoryImpl.kt:1719-1750`.
  - Capas: `PopularDealsPagingSource.kt:145-193`, `GameRepositoryImpl.kt:1635-1699`.
  - Montagem de `Deal`: `PopularDealsPagingSource.kt:103-131`, `GameRepositoryImpl.kt:1332-1360`.
  - `parseTimestamp`: 3 cópias.
- **Evidência:**
  - O guard de moeda de `1b3ae75` está só no repositório (COR-001).
  - O filtro `isExpectedCurrency()` do "popular" não existe no PagingSource.
  - O fallback de deslistados (`0e091ef`) não chegou aos PagingSources.
  - Dependências opcionais (`GgDealsApiService? = null`) criam ramos mortos.
- **Impacto prático:** a Home ("Populares") e a aba Deals ("trending") são a mesma funcionalidade com duas implementações. Jogos deslistados aparecem sem keyshop só na aba Deals, e cada correção futura tende a chegar a uma cópia só.
- **Sugestão de mitigação:** um `DealEnricher` injetável em `core:data` (keyshop com guard de moeda e deslistados, capas, ATL) usado pelos dois PagingSources e pelo repositório, com montagem de `Deal` só via `ItadMapper` e dependências obrigatórias.
- **Como verificar a correção:** `grep -rn "currentKeyshops" core/data` com uma única ocorrência e teste do enricher com resposta em USD.
- **Status:** Aberto

#### QLD-003 — `GameRepositoryImpl`: God class com 1955 linhas, 12 dependências e 30 métodos

- **Severidade:** Média · **Esforço:** G · **Confiança:** Alta
- **Dimensão e referência:** Qualidade › Large class, Long method; Arquitetura › ISP
- **Onde:** `core/data/.../repository/GameRepositoryImpl.kt:122-136` (12 dependências); `getGame` com 170 linhas (`:167-335`), `getDlcs` com 143, `getSteamPackages` com 111; enriquecimento Steam duplicado dentro de `getGame` (`:194-224` e `:292-322`); interface `GameRepository.kt` com 30 métodos; baseline do detekt com `LargeClass`, `LongParameterList`, 4×`LongMethod` e 3×`CyclomaticComplexMethod`
- **Evidência:** é o terceiro maior hotspot do repositório, com 30 commits.
- **Impacto prático:** é onde as correções transversais ficam incompletas (QLD-002). Cada coluna nova em `GameEntity` precisa ser preservada à mão nos dois blocos de `getGame` e no `upsert`, e `HomeViewModel` depende de 30 métodos para usar 3.
- **Sugestão de mitigação:** dividir por capacidade (metadados, preços, deals, extras da Steam, keyshop), mantendo `GameRepository` como fachada durante a transição. Primeiro passo barato: extrair `fetchSteamAppDetailsFields(appId, base)` e `coverUrlFrom(info)`.
- **Como verificar a correção:** classes com menos de 600 linhas e `LargeClass` removido do baseline com o detekt verde.
- **Status:** Aberto

#### QLD-004 — `GameDetailScreen.kt` com 2495 linhas e composable de 31 parâmetros

- **Severidade:** Média · **Esforço:** M · **Confiança:** Alta
- **Dimensão e referência:** Qualidade › Long method, Long parameter list
- **Onde:** `feature/game-detail/.../GameDetailScreen.kt:341-373` (`GameDetailContent`, 31 parâmetros, ~442 linhas); `parseDescriptionBlocks` com 157 linhas; 34 funções no arquivo; baseline com 8×`LongMethod` e `UnusedParameter isSaved`
- **Evidência:** é o segundo maior hotspot do repositório, com 31 commits.
- **Impacto prático:** cada seção nova do detalhe (HLTB, ProtonDB, Twitch, conquistas) exigiu editar o UiState, a chamada, a assinatura e o corpo, com conflito garantido entre branches. O parser HTML `private` não pode ser testado.
- **Sugestão de mitigação:** passar `uiState` e um objeto `GameDetailActions`; dividir o arquivo por seção em `components/`, como já foi feito com `AchievementsBottomSheet`; mover o parser para `DescriptionParser.kt`.
- **Como verificar a correção:** arquivo com menos de 600 linhas, nenhum composable com mais de 8 parâmetros sem default e as entradas `LongMethod` removidas do baseline.
- **Status:** Aberto

#### QLD-005 — Código morto em todas as camadas: ~1.000 linhas, 4 tabelas, SMTP em texto puro, 4+ dependências

- **Severidade:** Média · **Esforço:** M · **Confiança:** Alta (contagem de chamadores por grep)
- **Dimensão e referência:** Qualidade › código morto, YAGNI; Segurança › superfície desnecessária e credencial em texto puro (CWE-312). Consolida os achados equivalentes de Dados (`getTopDeals`) e Segurança (SMTP/JavaMail).
- **Onde:**
  - **Features placeholder sem navegação:** `feature/wishlist`, `feature/collection` e `feature/stores` (rotas em `NavGraph.kt:165-177`, sem `navigate`).
  - **Componentes da Home sem uso (464 linhas):** `AllTimeLowSection`, `CouponsSection`, `CriticsSection`, `F2PSection` e `FreeGamesSection`.
  - **Métodos sem chamador:** `getTopDeals`, `getLowestPriceDeals`, `getAllTimeLowDeals`, `getCoupons` e `findGameIdBySteamAppId` (`GameRepository.kt:55-94`, ~170 linhas). `getTopDeals`/`getAllTimeLowDeals` ainda violariam a FK de `deals` se reativados.
  - **Tabelas sem leitura nem escrita:** `deals`, `wishlist`, `search_history` (`insert` nunca chamado) e `price_history`.
  - **Preferências sem uso:** `UserPreferencesDataStore.kt:50-78` (`getCurrency` com padrão "USD", oposto ao BRL fixo).
  - **Configuração de e-mail/WhatsApp sem uso:** `NotificationConfigDataStore` com `EMAIL_SMTP_PASS` em DataStore **sem criptografia** (`:31-37,66-88`, 0 chamadores).
  - **Dependências sem uso:** `android-mail`/`android-activation` (`core/notifications/build.gradle.kts:47-48`, com `-keep class com.sun.mail.**` em `proguard-rules.pro:75-79`, que mantém a biblioteca inteira no APK), `coil-gif`, `lottie-compose`, Hilt/KSP em `core:ui`, além de `firebase-*`, `vico`, `leakcanary`, `turbine` e `junit-jupiter` no catálogo.
- **Evidência:** o commit `1b3ae75` ("currency hardening") endureceu `getLowestPriceDeals` e `getAllTimeLowDeals`, dois métodos que nunca rodam.
- **Impacto prático:**
  - Esforço gasto em código que não roda.
  - Tabelas mortas que exigem migração a cada versão.
  - Um caminho pronto para gravar a senha SMTP em claro e o JavaMail 1.x, que por padrão não confere a identidade do servidor.
  - KSP desnecessário no build.
  - Um `CLAUDE.md` que descreve como existentes recursos que não estão no código.
- **Sugestão de mitigação (decisão Q4):** remover tudo. As tabelas saem numa migração v21→v22 com `DROP TABLE` (teste de migração em TST-003). Ativar `UnusedPrivateMember` sem ignorar `@Composable`.
- **Como verificar a correção:**
  - Build e testes verdes.
  - O grep de cada símbolo removido não retorna nada.
  - `./gradlew :app:dependencies | grep com.sun.mail` vazio.
  - O APK fica menor.
- **Status:** Aberto

#### QLD-006 — Versão do app em texto fixo na Settings divergiu do `versionName` em 28 commits

- **Severidade:** Média · **Esforço:** P · **Confiança:** Alta
- **Dimensão e referência:** Qualidade › fonte única
- **Onde:** `feature/settings/.../SettingsScreen.kt:741` contra `app/build.gradle.kts:33-34`; o `CLAUDE.md` mantém um checklist manual para sincronizar os dois
- **Evidência:** divergiram em 28 commits (ex.: `9fbc129` com build 1.25.11 e Settings "v1.25.8"). Dos 40 commits do maior hotspot (`SettingsScreen.kt`), 19 só mudaram essa linha.
- **Impacto prático:** o usuário vê a versão errada em "Sobre", e o relato de bug cita uma versão que não corresponde ao APK.
- **Sugestão de mitigação:** ler a versão em runtime (`packageManager.getPackageInfo`), como `CrashReporter.kt:150-160` já faz, via `SettingsViewModel`, e remover o item do checklist.
- **Como verificar a correção:** `grep -rn "GameHunter v[0-9]" feature` vazio.
- **Status:** Aberto

#### QLD-007 — Gate do detekt afrouxado e baseline regenerado para absorver dívida nova

- **Severidade:** Média · **Esforço:** P · **Confiança:** Alta
- **Dimensão e referência:** Qualidade › complexidade cognitiva ≤ 15; "regras recorrentes viram verificação automática"
- **Onde:** `config/detekt/detekt.yml:18-20` (`LongMethod` 80), `:28-29` (`TooManyFunctions` desligado), `:30-32` (`CyclomaticComplexMethod` 20), `:38-39` (`MagicNumber` desligado), `:54-56` (ignora `@Composable`), `:83-86` (`TooGenericExceptionCaught`/`SwallowedException` desligados); `CognitiveComplexMethod` inativo; 84 itens em baselines de 14 módulos
- **Evidência:** o commit `87f7b37` regenerou os baselines de 10 módulos (de 66 para 84 itens) para o pipeline voltar a passar.
- **Impacto prático:** o baseline funciona como anistia contínua. A dívida nova (a terceira cópia de `enrichWithKeyshop`, por exemplo) entra nele em vez de bloquear o merge, e QLD-002, QLD-003 e QLD-004 estão todos suprimidos.
- **Sugestão de mitigação:**
  - Ativar `CognitiveComplexMethod` (15) e `TooManyFunctions` para código novo.
  - Política de "baseline só diminui", com uma verificação de contagem no CI.
  - Reativar as regras de exceção genérica com allowlist (CNF-003).
- **Como verificar a correção:** o CI falha se a soma de `<ID>` nos baselines crescer.
- **Status:** Aberto

#### DVO-002 — Dependências com ~2 anos, sem SCA nem atualização automatizada

- **Severidade:** Média · **Esforço:** M · **Confiança:** Média (CVEs não verificados: sem ferramenta de SCA instalada)
- **Dimensão e referência:** DevOps › atualizações automatizadas; SCA bloqueando CVEs críticas e altas
- **Onde:** `gradle/libs.versions.toml:3` (Kotlin 2.0.21), `:9` (Compose BOM 2024.12.01), `:15` (OkHttp 4.12.0), `:19` (Room 2.6.1), `:24` (Coil 3.0.4), `:27` (Media3 1.5.1); `.github/` sem `dependabot.yml` ou Renovate; `app/build.gradle.kts` com `desugar_jdk_libs` fora do catálogo
- **Evidência:** nenhuma configuração de atualização automática nem etapa de SCA no `ci.yml`.
- **Impacto prático:** correções de segurança e estabilidade (OkHttp/TLS, Media3, Room) não chegam ao app e ninguém fica sabendo de CVEs novas. O caso específico da biblioteca de criptografia está em SEG-009.
- **Sugestão de mitigação:** Dependabot para `gradle` e `github-actions`, com revisão semanal, e atualização em lotes pequenos com o CI verde (depende de DVO-001 e TST-001). Opcional: OSV-Scanner no CI.
- **Como verificar a correção:** `dependabot.yml` presente e PRs de atualização com CI verde.
- **Status:** Aberto

#### PRC-001 — Branch de longa duração concentra 21 versões não integradas e sem tag

- **Severidade:** Média · **Esforço:** M · **Confiança:** Alta
- **Dimensão e referência:** Processo › integração frequente na branch principal; DevOps › rastreabilidade do artefato
- **Onde:** branch `fix/crashes` (75 commits à frente de `master` desde 2026-04-30); `git tag` e `gh release list` param em v1.18.0; app em `versionName = "1.25.14"`
- **Evidência:** `git rev-list --count master..fix/crashes` = 75; 21 commits de versão (v1.19 a v1.25.14) fora da `master`.
- **Impacto prático:** a `master` (branch padrão do repositório público) está 7 versões atrás do que roda nos aparelhos. Não há tag que diga de qual commit saiu cada APK, então reproduzir um bug de uma versão ou voltar à anterior depende de achar o commit pela mensagem. O merge acumulado vira um PR de 75 commits que não dá para revisar.
- **Sugestão de mitigação:** integrar `fix/crashes` em `master` por PR (com o CI de DVO-001 verde); criar tags retroativas a partir dos commits `chore(release)`; tag + GitHub Release a cada versão; voltar às branches curtas do `WORKFLOW.md`.
- **Como verificar a correção:** `git rev-list --count master..fix/crashes` = 0 e `git tag` contendo v1.25.14.
- **Status:** Aberto

#### OPS-001 — Dados do usuário fora do backup e sem exportação: trocar de aparelho apaga tudo

- **Severidade:** Média · **Esforço:** M · **Confiança:** Alta
- **Dimensão e referência:** Operação › backups e restauração; Privacidade › portabilidade
- **Onde:** `app/src/main/res/xml/data_extraction_rules.xml:10-12,18-20` (exclui `dealhunter.db` de cloud-backup **e** de device-transfer); `backup_rules.xml` (o comentário admite: "Dados do usuário (jogos salvos, wishlists, alertas) ficam no Room que é excluído"); nenhuma exportação no código (ROADMAP D.14 em aberto, `docs/ROADMAP.md:598`)
- **Evidência:** `<exclude domain="database" path="dealhunter.db" />` dentro de `<device-transfer>`.
- **Impacto prático:** ao trocar de celular (inclusive pela transferência direta do Android), limpar dados ou reinstalar, o usuário perde Minha Lista, alvos de preço e alertas, sem aviso. O mesmo desfecho de DAD-001, por outro caminho.
- **Sugestão de mitigação (decisão de abordagem no plano):**
  - (a) Separar os dados do usuário num banco próprio incluído no backup, mantendo o cache excluído.
  - (b) Export/import manual (D.14).
  - (c) Ambos.

  O mínimo imediato é tirar o banco das exclusões de `device-transfer`.
- **Como verificar a correção:** uma transferência para aparelho novo (ou `adb shell bmgr`) preserva Minha Lista e alertas.
- **Status:** Aberto

#### DAD-004 — Tabela `games` (podada em 7 dias) é a única fonte de `publisher`/`steamAppId` dos jogos salvos

- **Severidade:** Baixa · **Esforço:** M · **Confiança:** Alta
- **Dimensão e referência:** Dados › modelo de persistência e integridade
- **Onde:** `PriceAlertWorker.kt:127-129`; `DatabaseCleanup.kt:30-35` (`deleteCachedBefore(sevenDaysAgo)` a cada `onCreate`, `DealHunterApp.kt:94`); migrações que zeram `cachedAt` (`DatabaseModule.kt:137,147,174,224`)
- **Evidência:** o worker lê `publisher` de `games`. Uma linha podada vira `publisher = ""`, tratado no código como "tolerável".
- **Impacto prático:** depois de cada migração que zera `cachedAt`, ou para jogos salvos não abertos há 7 dias, a inferência de DRM por publisher deixa de valer e podem chegar alertas de lojas que o usuário desativou.
- **Sugestão de mitigação:** excluir do prune os IDs que estão em `saved_games` (`... AND id NOT IN (SELECT gameId FROM saved_games)`) ou persistir `publisher`/`steamAppId` em `saved_games`.
- **Como verificar a correção:** teste de DAO em que o prune preserva o `games` dos jogos salvos.
- **Status:** Aberto

#### DAD-005 — "Limpar cache" zera a dedup; remover jogo deixa o alerta órfão

- **Severidade:** Baixa · **Esforço:** P · **Confiança:** Alta
- **Dimensão e referência:** Dados › integridade
- **Onde:** `DatabaseCleanup.kt:55` (`alertLogDao.deleteAll()`); `MyListRepositoryImpl.kt:108-110` (não apaga `price_alerts`); `SettingsViewModel.kt:346` (`onScheduleChanged` também zera o log)
- **Evidência:** `alertLogDao.deleteAll()` dentro de `clearCache`.
- **Impacto prático:** limpar o cache ou mudar o horário faz o próximo ciclo reenviar alertas já entregues. Remover e readicionar um jogo ressuscita o alerta antigo.
- **Sugestão de mitigação:** tirar `alert_log` do `clearCache` e do `onScheduleChanged`, e em `deleteGame` apagar `price_alerts` do jogo na mesma `@Transaction`.
- **Como verificar a correção:** testes de `clearCache` e de `deleteGame` com DAO em memória.
- **Status:** Aberto

#### SEG-005 — URLs vindas de APIs abertas sem allowlist de esquema/host

- **Severidade:** Baixa · **Esforço:** P · **Confiança:** Alta (fato); a exploração exige API comprometida e toque do usuário
- **Dimensão e referência:** Segurança › OWASP API10 (consumo inseguro de APIs), MASVS-PLATFORM-1, CWE-939
- **Onde:** `GameDetailScreen.kt:816,2028,2160`; `FreeGamesScreen.kt:57,152`; helper `core/ui/.../util/UriUtil.kt:12-22` (só trata exceções, e só a tela de grátis usa)
- **Evidência:** `onClick = { runCatching { uriHandler.openUri(price.url) } }`.
- **Impacto prático:** uma resposta adulterada pode levar o toque a `intent://`, `market://`, `tel:` ou `content://` em vez de uma página web. Os agregadores de giveaways aceitam links de terceiros.
- **Sugestão de mitigação:** centralizar em `openUriSafe` aceitando só `https` (e `http`, se necessário). Considerar Custom Tabs.
- **Como verificar a correção:** teste unitário do validador (`intent://`, `content://`, `javascript:` rejeitados).
- **Status:** Aberto

#### SEG-006 — PendingIntent da notificação e atalhos estáticos com Intent implícito

- **Severidade:** Baixa · **Esforço:** P · **Confiança:** Alta
- **Dimensão e referência:** Segurança › MASVS-PLATFORM-1, CWE-927
- **Onde:** `core/notifications/.../PriceAlertNotifier.kt:74-81` (sem `setPackage`); `app/src/main/res/xml/shortcuts.xml:10-12,21-23,32-34` (sem `targetPackage`). O padrão correto já existe em `RecentGameShortcutUpdater.kt:28-29`.
- **Evidência:** `Intent(Intent.ACTION_VIEW, deepLink)` sem pacote.
- **Impacto prático:** outro app que declare `dealHunter://game` passa a disputar o toque na notificação, o que abre espaço para uma tela falsa pedindo as chaves de API.
- **Sugestão de mitigação:** `.setPackage(context.packageName)` no PendingIntent; `android:targetPackage` e `android:targetClass` nos atalhos.
- **Como verificar a correção:** com um app de teste que registra o mesmo filtro, o toque abre o GameHunter direto, sem seletor.
- **Status:** Aberto

#### SEG-007 — FileProvider expõe o `filesDir` inteiro

- **Severidade:** Baixa · **Esforço:** P · **Confiança:** Alta
- **Dimensão e referência:** Segurança › MASVS-PLATFORM-1 (menor privilégio)
- **Onde:** `app/src/main/res/xml/file_paths.xml:3` (`<files-path name="diagnostics" path="." />`); uso único em `SettingsScreen.kt:548-566`; arquivo criado em `CrashReporter.kt:39`
- **Evidência:** `path="."` cobre `files/datastore/*` e qualquer arquivo futuro.
- **Impacto prático:** sem exploração hoje (provider não exportado), mas uma evolução que monte o caminho a partir de entrada externa viraria vazamento de arquivo.
- **Sugestão de mitigação:** gravar em `files/diagnostics/crash_log.txt` com `path="diagnostics/"`, ou compartilhar o texto via `EXTRA_TEXT`.
- **Como verificar a correção:** `getUriForFile` para `files/datastore/x` lança `IllegalArgumentException`.
- **Status:** Aberto

#### SEG-008 — Campos de chave com teclado comum e autocorreção; tela sem `FLAG_SECURE`

- **Severidade:** Baixa · **Esforço:** P · **Confiança:** Média (o comportamento varia por teclado)
- **Dimensão e referência:** Segurança › MASVS-STORAGE-2 / MASVS-PLATFORM-3 (cache de teclado, capturas de tela)
- **Onde:** `feature/settings/.../components/ApiKeyCard.kt:106-128` (`imeAction` só, sem `KeyboardType.Password`); `IgdbCredentialsCard.kt:127,150`; nenhum `FLAG_SECURE` no projeto
- **Evidência:** `KeyboardOptions(imeAction = ImeAction.Done)` com `PasswordVisualTransformation`, que não muda o tipo de entrada do teclado.
- **Impacto prático:** teclados podem aprender e sugerir a chave, e a miniatura em Recentes mostra a chave quando "Mostrar" está ativo.
- **Sugestão de mitigação:** `KeyboardType.Password` com `autoCorrectEnabled = false`, e `FLAG_SECURE` via `DisposableEffect` na tela de configurações.
- **Como verificar a correção:** o campo abre o teclado de senha sem sugestões, e Recentes mostra a tela em branco.
- **Status:** Aberto

#### SEG-009 — `security-crypto` 1.1.0-alpha06: API alfa e descontinuada

- **Severidade:** Baixa · **Esforço:** M · **Confiança:** Alta (release notes oficiais da 1.1.0-alpha07: "Deprecated all APIs in favour of existing platform APIs and direct use of Android Keystore")
- **Dimensão e referência:** Segurança › OWASP A03:2025 (cadeia de suprimentos), gestão de chaves
- **Onde:** `gradle/libs.versions.toml:21,96`; `core/data/build.gradle.kts:43`; `ApiKeyDataStore.kt:139-152`
- **Evidência:** `securityCrypto = "1.1.0-alpha06"`.
- **Impacto prático:** as chaves dependem de uma biblioteca que não vai evoluir e que tem problemas conhecidos de Keystore em alguns OEMs, origem do fallback frágil de SEG-004. Não há risco imediato, porque os algoritmos seguem adequados.
- **Sugestão de mitigação:** migrar para uma chave AES-GCM no Android Keystore com DataStore cifrado (ou Tink direto), com migração única dos valores, junto com SEG-004.
- **Como verificar a correção:** dependência removida e teste instrumentado de migração lendo as chaves antigas.
- **Status:** Aberto

#### RED-002 — Dez `OkHttpClient` independentes e nenhum cache HTTP

- **Severidade:** Baixa · **Esforço:** P · **Confiança:** Alta
- **Dimensão e referência:** Redes › pools de conexão reutilizados
- **Onde:** `core/network/.../di/NetworkModule.kt:97,122,149,175,204,229,255,293,321,351` (cada um com `OkHttpClient.Builder()` novo); `api.steampowered.com` servido por dois clientes; o Coil usa outro cliente padrão, sem `callTimeout` (`DealHunterApp.kt:56-72`)
- **Evidência:** nenhum `newBuilder()` a partir de um cliente base e nenhum `Cache(...)`.
- **Impacto prático:** pools e dispatchers separados significam mais handshakes TLS, mais threads e mais bateria no detalhe, que chama vários serviços. Também não há ponto único para limitar a concorrência por host (útil para RED-001).
- **Sugestão de mitigação:** um cliente base `@Singleton` com os clientes específicos derivados via `base.newBuilder()`. Passar o cliente base ao Coil.
- **Como verificar a correção:** teste de DI confirmando `connectionPool()` e `dispatcher()` compartilhados.
- **Status:** Aberto

#### RED-003 — `HltbEndpointResolver` lê HTML/JS sem limite de bytes nem prazo global, segurando o Mutex

- **Severidade:** Baixa · **Esforço:** P · **Confiança:** Alta
- **Dimensão e referência:** Redes › deadline e tamanho máximo de resposta
- **Onde:** `core/network/.../service/HltbEndpointResolver.kt:79-105,107-117` (`resp.body?.string()` sem limite); `HltbRepositoryImpl.kt:99,111` (sem `withTimeout`). O padrão com limite já existe em `GameRepositoryImpl.kt:1051-1056,1609-1614`.
- **Evidência:** laço sequencial por todos os `<script src>` e leitura integral de cada um.
- **Impacto prático:** no primeiro uso após cada cold start, o app pode baixar vários MB de chunks Next.js em rede móvel, e todas as buscas HLTB ficam esperando no Mutex. Afeta só quem ativou o HLTB.
- **Sugestão de mitigação:** limitar bytes e número de chunks, `withTimeout` global caindo no fallback, e persistir o path descoberto com TTL. Junto com CNC-001.
- **Como verificar a correção:** MockWebServer com 40 chunks lentos: `resolve()` retorna dentro do prazo.
- **Status:** Aberto

#### PRV-001 — `PRIVACIDADE.md`/`SEGURANCA.md` divergem do que o código faz

- **Severidade:** Baixa (era Média; rebaixado porque a distribuição é por APK num círculo pequeno, sem formulário Data Safety, conforme Q1) · **Esforço:** P · **Confiança:** Alta
- **Dimensão e referência:** Privacidade › inventário de dados; LGPD art. 6º, VI (transparência)
- **Onde:**
  - `docs/seguranca/PRIVACIDADE.md:50,118` (diz que as credenciais SMTP são cifradas; não são, QLD-005).
  - `:67-72` (diz que nada do uso sai do aparelho; o worker envia periodicamente todos os IDs da lista à ITAD com a chave do usuário, e HLTB e Twitch recebem o título de cada jogo aberto).
  - `:76-86` (omite HLTB, ProtonDB, SteamCharts, Twitch Helix, GitHub Gist e Google Fonts).
  - `:63` (diz que o User-Agent é genérico; o HLTB recebe um User-Agent de Chrome).
  - `:44` (Crashlytics), `:104` (`READ_EXTERNAL_STORAGE`), `:121` (cache OkHttp): nada disso existe. Cobre a v1.8.0.
  - `SEGURANCA.md:31,64,102`: validação de UUID, sufixo `.debug` e `steam_key` inexistentes.
  - `docs/api/AUTENTICACAO.md:34-35,60,118`.
- **Evidência:** "Versão coberta: v1.8.0" num app na v1.25.14.
- **Impacto prático:** quem lê a política (usuários e colaboradores do repositório público) recebe afirmações falsas sobre o que sai do aparelho e como as credenciais são guardadas.
- **Sugestão de mitigação:** reescrever as tabelas "Dados compartilhados" e "Armazenamento local" a partir de `NetworkModule.kt` e do worker, declarar as fontes não oficiais como risco aceito (premissa Q13) e versionar junto com o checklist de release.
- **Como verificar a correção:** cada `baseUrl` aparece na lista de terceiros, e a versão coberta é igual ao `versionName`.
- **Status:** Aberto

#### PRV-002 — Cookie fixo contorna o age gate da Steam para todos os usuários

- **Severidade:** Baixa · **Esforço:** P · **Confiança:** Alta (fato); Média (enquadramento)
- **Dimensão e referência:** Privacidade › proteção de menores e termos de APIs de terceiros
- **Onde:** `core/network/.../di/NetworkModule.kt:260-269` (`birthtime=628502401; wants_mature_content=1` em toda requisição à Store); `PRIVACIDADE.md:164` (público "13+")
- **Evidência:** cookie fixo no interceptor do cliente `steamStore`.
- **Impacto prático:** o app afirma à Steam, por todo usuário, que ele é adulto. Conteúdo com restrição etária aparece sem nenhuma opção dentro do app.
- **Sugestão de mitigação:** opção "Exibir conteúdo adulto" desligada por padrão, enviando o cookie só quando ativada.
- **Como verificar a correção:** com a opção desligada, a requisição não leva o cookie `birthtime`.
- **Status:** Aberto

#### CNF-004 — `async` de `getGame` sem proteção: exceção fora do `try` derruba o app

- **Severidade:** Baixa · **Esforço:** P · **Confiança:** Alta (mecanismo); Baixa (probabilidade)
- **Dimensão e referência:** Concorrência › concorrência estruturada
- **Onde:** `GameDetailViewModel.kt:321,330,378-381`; código fora do `try` em `GameRepositoryImpl.kt:169-178,224`
- **Evidência:** `val gameDeferred = async { gameRepository.getGame(gameId) }` é o único `async` do bloco sem `runCatching`.
- **Impacto prático:** uma `SQLiteException` (banco travado ou blob grande demais) no `getById` cancela o pai e derruba o app em vez de mostrar o erro.
- **Sugestão de mitigação:** `async { suspendRunCatching { ... } }` (CNF-003) ou `supervisorScope`.
- **Como verificar a correção:** teste do ViewModel com `getGame` lançando `SQLiteException` resulta em `uiState.error != null`, sem crash.
- **Status:** Aberto

#### CNF-005 — `CrashReporter` corta o crash mais recente ao truncar; escrita não atômica

- **Severidade:** Baixa · **Esforço:** P · **Confiança:** Alta
- **Dimensão e referência:** SO › logs com rotação, escrita atômica
- **Onde:** `core/data/.../diagnostics/CrashReporter.kt:53-69` (`file.writeText(combined.take(MAX_FILE_BYTES))` em `:68`)
- **Evidência:** `take` mantém o início (crashes antigos) e corta o fim (o crash atual).
- **Impacto prático:** com traces grandes, justamente o último crash, o mais importante, é o que sai truncado ou some. Se o processo morrer durante o `writeText`, o log inteiro se perde.
- **Sugestão de mitigação:** `takeLast` (ou reduzir a rotação até caber) e `AtomicFile`.
- **Como verificar a correção:** teste com 5 entradas grandes em que a última fica íntegra.
- **Status:** Aberto

#### CNC-001 — `HltbEndpointResolver` guarda em cache o fallback obtido por falha

- **Severidade:** Baixa · **Esforço:** P · **Confiança:** Alta
- **Dimensão e referência:** Concorrência › nenhum I/O segurando lock; Confiabilidade › degradação
- **Onde:** `core/network/.../service/HltbEndpointResolver.kt:255-257,263-301`; invalidação só em 403 (`HltbRepositoryImpl.kt:84-95`)
- **Evidência:** `cachedPath ?: discoverPath().also { cachedPath = it }`, e `discoverPath()` devolve o fallback quando está offline.
- **Impacto prático:** se a primeira consulta HLTB do processo ocorrer offline, um caminho possivelmente errado fica em cache. As chamadas seguintes dão 404, que não invalida, e o HLTB fica quebrado até o processo reiniciar.
- **Sugestão de mitigação:** não guardar em cache o fallback vindo de falha (ou guardar com TTL curto), invalidar também em 404 e checar `ensureActive()` entre chunks.
- **Como verificar a correção:** cliente falso que falha na 1ª descoberta e responde na 2ª: a 2ª consulta usa o caminho real.
- **Status:** Aberto

#### CNC-002 — `IgdbTokenAuthenticator`: perdedores do CAS terminam em 401 durante o refresh

- **Severidade:** Baixa · **Esforço:** P · **Confiança:** Alta
- **Dimensão e referência:** Concorrência › check-then-act
- **Onde:** `core/network/.../interceptor/IgdbTokenAuthenticator.kt:116-119,149-160`
- **Evidência:** `if (!isRefreshing.compareAndSet(false, true)) return retryWithCurrentToken(response)` devolve `null` enquanto o token ainda é o antigo.
- **Impacto prático:** em rajadas logo após o token expirar, trailers e o card do Twitch somem naquela abertura. É degradação de enriquecimento secundário. A renovação depende também do Client Secret, que o app nunca grava (pergunta em aberto P1).
- **Sugestão de mitigação:** os perdedores aguardam o refresh com espera limitada (`CompletableFuture` compartilhado, 5 s) e repetem com o token novo.
- **Como verificar a correção:** MockWebServer com dois 401 paralelos e um refresh lento: os dois terminam em 200.
- **Status:** Aberto

#### PRF-006 — Feed de Deals com filtro de loja encadeia 3–4 round-trips sequenciais por página

- **Severidade:** Baixa · **Esforço:** P · **Confiança:** Média
- **Dimensão e referência:** Performance › chamadas independentes em paralelo
- **Onde:** `core/data/.../paging/DealsPagingSource.kt:251-309` e `:36`
- **Evidência:** `getDeals` → `[getHistoryLow ‖ (getGameInfo → GG.deals → filterToStoreLeader: getPrices)]`, e o `getPrices` só depende dos IDs.
- **Impacto prático:** com filtro restritivo, até 8 cargas vazias seguidas de ~4 RTTs cada, ou seja, vários segundos de spinner.
- **Sugestão de mitigação:** disparar o `getPrices` em `async` junto com o ATL.
- **Como verificar a correção:** tempo até o primeiro item com o filtro "Steam + HOT", medido antes e depois.
- **Status:** Aberto

#### PRF-007 — Sem Baseline Profile nem Macrobenchmark

- **Severidade:** Baixa · **Esforço:** M · **Confiança:** Alta (ausência); Média (ganho)
- **Dimensão e referência:** Performance › otimizar com medição e linha de base
- **Onde:** `app/build.gradle.kts` (sem `androidx.baselineprofile`); `settings.gradle.kts` sem módulo `:benchmark`; `docs/operacao/TESTES.md` ("Macrobenchmark: Nenhum")
- **Evidência:** nenhum plugin nem módulo de benchmark.
- **Impacto prático:** o código próprio roda interpretado ou em JIT nas primeiras aberturas, e não há como confirmar se PRF-001, PRF-002 e PRF-005 melhoraram.
- **Sugestão de mitigação:** módulo `:baselineprofile` cobrindo cold start, Home, scroll de Deals e Detalhe, com `StartupTimingMetric` e `FrameTimingMetric`.
- **Como verificar a correção:** `timeToInitialDisplayMs` medido antes e depois.
- **Status:** Aberto

#### FRT-006 — Carrossel da Home avança a cada 4 s sem pausa (TalkBack)

- **Severidade:** Baixa · **Esforço:** P · **Confiança:** Alta
- **Dimensão e referência:** Frontend › WCAG 2.2 2.2.2 (pausar, parar, ocultar)
- **Onde:** `feature/home/.../components/HeroCarousel.kt:64-69`
- **Evidência:** `while (true) { delay(4_000); pagerState.animateScrollToPage(...) }`.
- **Impacto prático:** com TalkBack, o card em foco troca a cada 4 s. Hipótese: um arraste no momento do tick encerra o loop.
- **Sugestão de mitigação:** não avançar com leitor de tela ativo ou durante interação, e proteger o `animateScrollToPage` com `try/catch` verificando `isActive`.
- **Como verificar a correção:** com TalkBack, o foco permanece no card por 10 s.
- **Status:** Aberto

#### FRT-007 — Alvos de toque menores que 48 dp

- **Severidade:** Baixa · **Esforço:** P · **Confiança:** Média
- **Dimensão e referência:** Frontend › WCAG 2.2 2.5.8, diretriz Android de 48 dp
- **Onde:** `MyListScreen.kt:444-450` (32 dp); `GameDetailScreen.kt:2027-2029` (36 dp) e `:2060-2062` (copiar cupom, 28 dp); `CouponsSection.kt:191`
- **Evidência:** `IconButton(modifier = Modifier.size(28.dp))`.
- **Impacto prático:** errar o "remover" no card pequeno abre o jogo, e o botão de copiar cupom é difícil de acertar.
- **Sugestão de mitigação:** remover o `.size(<48.dp)` do `IconButton` e reduzir só o `Icon`.
- **Como verificar a correção:** Accessibility Scanner ("Touch target").
- **Status:** Aberto

#### FRT-008 — Todas as strings da UI no código (0 `stringResource`)

- **Severidade:** Baixa · **Esforço:** G · **Confiança:** Alta
- **Dimensão e referência:** Frontend › i18n
- **Onde:** 153 `Text("...")` e 26 `contentDescription` literais; `strings.xml` com 11 linhas; já registrado em `docs/design/INTERNACIONALIZACAO.md`
- **Evidência:** grep por `stringResource` sem resultados.
- **Impacto prático:** baixo enquanto o app for só pt-BR (premissa Q11). Os efeitos atuais são a falta de plurais ("1 jogos") e os rótulos de acessibilidade espalhados.
- **Sugestão de mitigação:** regra "string nova vai para `strings.xml`", começando pelos `contentDescription` (FRT-002) e pelos plurais.
- **Como verificar a correção:** lint `HardcodedText` nos arquivos novos.
- **Status:** Aberto

#### FRT-009 — Esquema de deep link `dealHunter` com maiúscula: links externos não abrem o app

- **Severidade:** Baixa · **Esforço:** P · **Confiança:** Média
- **Dimensão e referência:** Frontend › deep links e compatibilidade
- **Onde:** `app/src/main/AndroidManifest.xml:58-106` (`android:scheme="dealHunter"`); `NavGraph.kt:24`; `NavGraph.kt:42` (`home`) e `:181` (`events`) têm deep link sem intent-filter correspondente
- **Evidência:** a documentação do Android diz que o matching de esquema diferencia maiúsculas e recomenda minúsculas, e navegadores normalizam para `dealhunter://`.
- **Impacto prático:** os usos internos funcionam, mas um link externo não abre o app.
- **Sugestão de mitigação:** declarar também `android:scheme="dealhunter"`, mantendo o antigo por compatibilidade com atalhos já criados.
- **Como verificar a correção:** `adb shell am start -a android.intent.action.VIEW -d "dealhunter://game/<id>"` abre o detalhe.
- **Status:** Aberto

#### TST-006 — Testes e repositórios dependem do relógio real

- **Severidade:** Baixa · **Esforço:** P · **Confiança:** Alta
- **Dimensão e referência:** Testes › determinismo (relógio controlado por abstração)
- **Onde:** `GameRepositoryImpl.kt:1710-1713`; `PriceAlertWorker.kt:150,181`; `MyListViewModel.kt:321`; `MyListScreen.kt:405-409`; testes `EventCalendarRepositoryImplTest.kt:74,107,126` e `HltbRepositoryImplTest.kt:63`
- **Evidência:** `System.currentTimeMillis()` direto, com testes usando margens de 1 s.
- **Impacto prático:** impede testar bordas exatas de TTL e de dedup (TST-002, COR-007).
- **Sugestão de mitigação:** injetar `java.time.Clock` via Hilt e usar `Clock.fixed` nos testes.
- **Como verificar a correção:** testes de borda "expira exatamente em TTL+1 ms" passam de forma determinística.
- **Status:** Aberto

#### OBS-003 — Crash log sem tela atual, sem trilha e com horário sem fuso

- **Severidade:** Baixa · **Esforço:** P · **Confiança:** Alta
- **Dimensão e referência:** Observabilidade › timestamp em UTC e contexto
- **Onde:** `core/data/.../diagnostics/CrashReporter.kt:26-27` (`"HH:mm - dd-MM-yyyy"`, sem segundos nem offset) e `:83-98`
- **Evidência:** a entrada só tem versão, aparelho, Android e thread.
- **Impacto prático:** com o trace em mãos, ainda não se sabe em que tela o crash ocorreu nem o que veio antes.
- **Sugestão de mitigação:** registrar a rota atual (`lastRoute`), usar `ISO_OFFSET_DATE_TIME` e anexar o buffer de OBS-001.
- **Como verificar a correção:** um crash de teste no detalhe registra `route: game/{gameId}` e o horário ISO.
- **Status:** Aberto

#### QLD-008 — Keyshop identificado por 3 sentinelas diferentes; rótulo de UI usado como controle

- **Severidade:** Baixa · **Esforço:** P · **Confiança:** Alta
- **Dimensão e referência:** Qualidade › primitive obsession, strings mágicas
- **Onde:** `storeId = "keyshop"` em ~7 arquivos; `KEYSHOP_STORE_ID = -1` (`PriceAlert.kt:9`); `storeName == "Keyshop"` como decisão em `DealsPagingSource.kt:86,299` e `PopularDealsPagingSource.kt:195`; flags `"H"`/`"N"`/`"S"` literais em ~10 pontos apesar de `DealFlagFilter.apiFlag`
- **Evidência:** `CheckPriceAlertsUseCase.kt:26-29` compara a constante Int do alerta com a String do `Price`.
- **Impacto prático:** trocar o rótulo visível quebra em silêncio o filtro "somente keyshop" e o `filterToStoreLeader`.
- **Sugestão de mitigação:** `object KeyshopStore { ID; LABEL }`, um campo `source` em `Deal` e um enum `ItadFlag`. Fazer junto com QLD-001.
- **Como verificar a correção:** `grep -rn '"[Kk]eyshop"'` só nas constantes.
- **Status:** Aberto

#### QLD-009 — Mapeamento DTO→`Price` reimplementado inline, divergindo do `ItadMapper`

- **Severidade:** Baixa · **Esforço:** P · **Confiança:** Alta (divergência); Baixa (impacto visível)
- **Dimensão e referência:** Arquitetura › mapeamento único entre DTO e domínio
- **Onde:** `ItadMapper.toPriceList` (`ItadMapper.kt:34-47`, usado só pelo worker) × `GameRepositoryImpl.getGamePrices` (`:365-379`) × `getGamePricesBatch` (`:398-410`)
- **Evidência:** `getGamePrices` não preenche `flag` nem normaliza `voucher` vazio, e `getGamePricesBatch` não preenche `storeLow`.
- **Impacto prático:** o ramo `flag == "H" || "N"` de `BestOfferResolver.kt:56-57` nunca é verdadeiro no detalhe (mascarado pela comparação com o ATL). Cada campo novo precisa ser lembrado em 3 lugares.
- **Sugestão de mitigação:** `ItadMapper.toPriceList` como mapeador único, com o filtro de loja e moeda aplicado depois.
- **Como verificar a correção:** teste de mapper com `flag`, `voucher = ""` e `storeLow`.
- **Status:** Aberto

#### ARQ-004 — `core:domain` é módulo Android com Compose runtime, Paging Android e `UiState`

- **Severidade:** Baixa · **Esforço:** M · **Confiança:** Alta
- **Dimensão e referência:** Arquitetura › domínio sem dependência de framework
- **Onde:** `core/domain/build.gradle.kts:2,29-33` (`android.library`, `paging-runtime`, `compose.runtime:1.7.6` fora do catálogo); `@Immutable`/`@Stable` em 16 modelos; `core/domain/.../model/UiState.kt`; `PagingData` em `GameRepository.kt:3`
- **Evidência:** `implementation("androidx.compose.runtime:runtime:1.7.6")`.
- **Impacto prático:** o domínio não roda como JVM puro nos testes, a versão do Compose runtime pode divergir da BOM e `UiState` no domínio mistura estado de tela com regra.
- **Sugestão de mitigação:** `UiState` para `core:ui`, `paging-common` no lugar de `paging-runtime` e `stabilityConfigurationFile` no compilador Compose das features. Depois, `kotlin("jvm")`.
- **Como verificar a correção:** `grep -rn "^import androidx\.\(compose\|paging\)" core/domain` vazio.
- **Status:** Aberto

#### LNG-001 — Nomes totalmente qualificados no meio do código escondem dependências

- **Severidade:** Baixa · **Esforço:** P · **Confiança:** Alta
- **Dimensão e referência:** Linguagem › idioma Kotlin e legibilidade
- **Onde:** `GameDetailViewModel.kt:120,126,171,179,269` (`android.text.Html.fromHtml` no ViewModel), `:340,345,537,579`; `SearchGamesUseCase.kt:24,32`; `PopularDealsPagingSource.kt:326`; `PriceAlertWorker.kt:286`; `GameRepositoryImpl.kt:1817`
- **Evidência:** `com.dealhunter.app.core.data.util.applyPublisherInferenceToPrices(` sem import.
- **Impacto prático:** o levantamento de acoplamento por imports não enxerga o uso de `core.data` pelo detalhe, e quem refatora com base em "Find usages" de import pode quebrar a feature.
- **Sugestão de mitigação:** importar normalmente e levar a conversão HTML→texto para o mapeamento em `core:data`.
- **Como verificar a correção:** `grep -rnE "= com\.dealhunter|\(com\.dealhunter|android\.text\.Html" feature` vazio.
- **Status:** Aberto

#### LNG-002 — Preferências enumeradas como `String` com parse inconsistente; números mágicos de tempo

- **Severidade:** Baixa · **Esforço:** P · **Confiança:** Alta
- **Dimensão e referência:** Linguagem › enum/sealed para estados fechados; Qualidade › números mágicos
- **Onde:** `UserPreferencesDataStore.kt:80+` (`Flow<String>`); `DealsViewModel.kt:73` (`valueOf` sem fallback) contra `MyListViewModel.kt:152,180,194` (`runCatching`); TTL de 24h repetido em `MyListViewModel.kt:61` e `MyListScreen.kt:408`; `GameDetailViewModel.kt:543-544`; `DealsPagingSource.kt:111` (`* 1.01`), `:152,203`
- **Evidência:** `ViewMode.valueOf(mode)` sem tratamento.
- **Impacto prático:** um valor inválido derruba a aba Deals, mas não a Minha Lista (relacionado a CNF-002), e o selo "desatualizado" pode divergir do refresh se só um dos dois 24h mudar.
- **Sugestão de mitigação:** expor `Flow<ViewMode>` com parse seguro centralizado (via a interface de ARQ-001) e `const val PRICE_STALE_THRESHOLD = 24.hours` compartilhado.
- **Como verificar a correção:** `grep -rn "valueOf(" feature` vazio.
- **Status:** Aberto

#### DOC-001 — Documentação defasada; o único documento atual (`CLAUDE.md`) não é versionado

- **Severidade:** Baixa · **Esforço:** P · **Confiança:** Alta
- **Dimensão e referência:** Documentação › README, C4, sincronização com o código. Consolida a divergência do `CLAUDE.md` com o código apontada por Dados e Arquitetura.
- **Onde:**
  - `docs/arquitetura/ARQUITETURA.md:78` ("dealhunter.db v6", 8 tabelas; real: v21, 10 tabelas).
  - `docs/TELAS_E_FLUXOS.md:5` e `docs/design/*.md:5` (v1.8.0).
  - `docs/README.md:6` (v1.25.4).
  - `docs/backend/BANCO_DE_DADOS.md` (até v20).
  - `docs/operacao/TESTES.md` ("1 arquivo de teste").
  - `.gitignore:22` ignora `CLAUDE.md`.
  - O próprio `CLAUDE.md` diverge do código em vários pontos:
    - TTL do HLTB é 30 dias, não 7, e a PK é `queryNorm`;
    - as migrações 1–3 não são destrutivas;
    - Wishlist "com alertas", histórico de busca e Vico não existem;
    - `resolveBestOffer` não é "fonte única";
    - a renovação do token Twitch não funciona (P1).
- **Evidência:** campos "Versão coberta" defasados em 17 versões.
- **Impacto prático:** quem consulta `docs/` (colaboradores do repositório público) ou o `CLAUDE.md` (inclusive agentes) parte de premissas erradas. A descrição de migrações destrutivas contribuiu para DAD-001.
- **Sugestão de mitigação:** versionar o `CLAUDE.md` (ou mover o conteúdo para `docs/arquitetura`), corrigir as divergências e atualizar ARQUITETURA, BANCO_DE_DADOS e TESTES. Adicionar ao template de PR o item "docs com Versão coberta atualizada".
- **Como verificar a correção:** "Versão coberta" dos documentos alterados igual à versão do app e `git ls-files CLAUDE.md` retornando o arquivo.
- **Status:** Aberto

#### DOC-002 — Sem registro de decisões de arquitetura (ADRs)

- **Severidade:** Baixa · **Esforço:** P · **Confiança:** Alta
- **Dimensão e referência:** Documentação › ADRs (MADR)
- **Onde:** nenhum ADR em `docs/`. As decisões (alarme exato em vez de WorkManager periódico, filtro de lojas opt-out, keyshop no melhor preço, TTLs, moeda BRL fixa) estão só no CHANGELOG e no `CLAUDE.md`.
- **Evidência:** `find docs -iname '*adr*'` vazio.
- **Impacto prático:** o porquê das escolhas se perde e decisões já tomadas tendem a ser reabertas (por exemplo, a remoção do `PeriodicWorkRequest` e ASY-004).
- **Sugestão de mitigação:** `docs/adr/` com MADRs curtos para as 4 ou 5 decisões estruturais existentes, incluindo as desta revisão.
- **Como verificar a correção:** os ADRs existem e são citados pelos PRs que mudam essas áreas.
- **Status:** Aberto

#### DVO-003 — Higiene do pipeline: ações por tag, sem `permissions`, sem scanner de segredos, APK debug publicado

- **Severidade:** Baixa · **Esforço:** P · **Confiança:** Alta
- **Dimensão e referência:** DevOps › segurança do pipeline (OWASP Top 10 CI/CD)
- **Onde:** `.github/workflows/ci.yml:20,23,29,48,58` (`@v4`/`@v3`); sem bloco `permissions:`; sem gitleaks/CodeQL; `:56-62` publica como artefato o APK **debug** (debuggable) de todo push em `master`, num repositório público
- **Evidência:** `uses: actions/checkout@v4`; `name: app-debug`.
- **Impacto prático:** risco baixo hoje (o workflow não usa segredos), mas uma ação comprometida por tag roda com o token padrão, segredos novos não são barrados antes do push e o APK debug disponível publicamente pode ser confundido com uma versão distribuível (relacionado a SEG-001).
- **Sugestão de mitigação:** `permissions: contents: read`; ações fixadas por SHA (mantidas pelo Dependabot); job de gitleaks; parar de publicar o APK debug ou restringir o acesso.
- **Como verificar a correção:** o workflow com `permissions` mínimas e SHAs, e o gitleaks rodando no PR.
- **Status:** Aberto

## 4. Esclarecimentos e perguntas em aberto

### Esclarecimentos da Fase 1.5

| # | Tipo | Pergunta | Resposta ou premissa | Origem | Apontamentos afetados |
| --- | --- | --- | --- | --- | --- |
| Q1 | Intenção | Como o app é distribuído? | Só APK, círculo pequeno. As permissões barradas pela Play (`USE_EXACT_ALARM`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, FGS `dataSync`) viram observação sem apontamento; PRV-001 rebaixado para Baixa; SEG-001 mantido em Alta | Usuário | SEG-001, SOP-001, PRV-001 |
| Q2 | Intenção | O `PriceMonitorService` tem algum propósito? | Não; remover o serviço e o toggle | Usuário | SOP-001, ASY-001 |
| Q3 | Intenção | Regra de deduplicação dos alertas | Uma notificação por jogo por ciclo agendado, com nova notificação se o preço cair abaixo do último notificado | Usuário | COR-007 |
| Q4 | Intenção | O que fazer com o código sem uso | Remover tudo; tabelas com `DROP` numa migração v21→v22 | Usuário | QLD-005 |
| Q5 | Intenção | "Testar" a chave deve salvá-la? | Testar sem persistir; salvar só no "Salvar" | Premissa assumida | SEG-003 |
| Q6 | Intenção | Contra qual mínimo histórico comparar o keyshop nos selos? | Contra o mínimo do próprio canal keyshop (`historicalKeyshops`), como o `BestOfferResolver`; descartados o ATL oficial (quase todo keyshop viraria HOT) e nunca dar selo | Premissa assumida | QLD-001 |
| Q7 | Intenção | Limite mínimo do alerta percentual | 5%, com padrão de 50% | Premissa assumida | COR-002 |
| Q8 | Intenção | O snapshot da Minha Lista deve ter todas as lojas, independente do filtro do alerta? | Sim; o filtro do alerta só decide o disparo | Premissa assumida | COR-004 |
| Q9 | Abordagem | Onde centralizar as regras de preço e qual política de use cases | `core:domain`, funções puras; use case só onde há regra; descartados `core:ui` (worker dependeria de Compose), `core:data` (mantém ARQ-001) e "use case para tudo" (cerimônia desproporcional) | Premissa assumida (abordagem claramente superior) | QLD-001, ARQ-001, ARQ-003 |
| Q10 | Intenção | Com `POST_NOTIFICATIONS` negada, o worker grava o `alert_log`? | Não grava; o alerta fica pendente até as notificações voltarem | Premissa assumida | ASY-003 |
| Q11 | Intenção | Internacionalização é objetivo? | Não; o app é só pt-BR, e strings novas vão para `strings.xml` | Premissa assumida | FRT-008 |
| Q12 | Abordagem | Nomenclatura DealHunter × GameHunter | Manter `applicationId`, banco e deep link (mudar quebra dados e atualização); documentar "DealHunter" como nome interno legado; sem apontamento | Premissa assumida | — |
| Q13 | Intenção | As integrações não oficiais (HLTB por engenharia reversa, raspagem da Steam, SteamCharts, ProtonDB) são risco aceito? | Sim: opt-in e com degradação; declarar como fontes não oficiais | Premissa assumida | PRV-001 |

### Perguntas em aberto

- **P1 — Renovação do token Twitch/IGDB (afeta CNC-002 e DOC-001):** o `IgdbTokenAuthenticator` exige `client_secret`, mas nenhum caminho do app o grava (desde `0b02159`), e a UI só pede Client ID e token. Na prática, os recursos IGDB/Twitch param em silêncio quando o token expira (~60 dias), embora a documentação prometa renovação. Opções para o plano: (a) pedir Client ID + Secret e gerar o token no app (recomendado); (b) acrescentar só o campo Secret; (c) remover o authenticator e avisar na UI quando o 401 ocorrer.
- **P2 — Alerta de preço máximo e jogo que fica grátis (afeta CheckPriceAlertsUseCase):** hoje `MAX_PRICE` exige `current > 0`, então um jogo a R$ 0 (100% de desconto) não dispara. Deve disparar quando `current == 0 && cut == 100`? Se sim, vira um apontamento de severidade Média.
- **P3 — Por que o `ProcessPhoenix.triggerRebirth` após trocar a chave ITAD (afeta ASY-003):** os interceptors já leem a chave em memória, e o reinício mata um worker em andamento. Investigar o que de fato fica com a chave velha (PagingSources? estado de ViewModel?) e invalidar só isso.
- **P4 — Tema claro e cores dinâmicas (afeta FRT-005):** `darkTheme = true` está fixo, `LightColorScheme` nunca é usado, e as cores dinâmicas misturam o fundo do papel de parede com cores fixas escuras. O app é só escuro? Se for, remover o esquema claro e limitar as cores dinâmicas ao destaque.
- **P5 — Refresh automático da Minha Lista a cada abertura (afeta PRF-002):** manter, com lote e limite de 1 vez por hora, ou confiar no worker e deixar só o pull-to-refresh?

## 5. Pontos positivos

- **Segredos:** nenhum segredo em nenhum dos 148 commits de todas as branches (inclusive remotas); keystore, `local.properties` e scripts de token nunca foram commitados.
- **Logs em release controlados:** `HttpLoggingInterceptor.Level.NONE` em release, `Timber` só em debug, nenhum `Log.*`/`println`/`printStackTrace`.
- **TLS e componentes:** todas as `baseUrl` em `https`, sem `TrustManager` customizado, cleartext bloqueado pelo targetSdk 35; não usar pinning contra APIs de terceiros é a escolha certa. Só a `MainActivity` é exportada; receivers e serviço com `exported="false"`; PendingIntents com `FLAG_IMMUTABLE`.
- **Timeouts explícitos** (connect, read, write e call) em todos os clientes (`NetworkModule.kt:45-65`), e cliente OAuth separado evitando recursão no `Authenticator`.
- **Migrações 9→21 corretas:** batem coluna a coluna com os schemas exportados; `MIGRATION_8_9` recria `deals` com FK CASCADE e filtra órfãos; `@Upsert` em vez de `REPLACE` evita apagar em cascata.
- **Filtro de moeda BRL aplicado de forma ampla e documentada** (worker, preços, histórico, bundles, DLCs, Home, `GgDealsMapper`); comentários que explicam o porquê das regras de loja e moeda. Esse conhecimento deve acompanhar o código quando ele for centralizado.
- **Arquitetura:** nenhuma entidade Room, DTO ou tipo Retrofit chega às features; grafo de módulos acíclico, sem acoplamento entre features; `ApiKeyProvider` (porta em `core:network`, implementação em `core:data`) é o modelo de inversão a replicar.
- **Kotlin e Hilt disciplinados:** um único `!!` em todo o `main`, nenhum `GlobalScope`, nenhum `object` com estado mutável, `@Singleton` coerente, `@ApplicationContext` onde há `Context`.
- **Ciclo de vida da UI:** `collectAsStateWithLifecycle` em todas as telas, `SavedStateHandle` para o `gameId`, ExoPlayer liberado em `DisposableEffect`, `key` em todas as listas lazy, busca com `debounce` + `flatMapLatest` + `cachedIn`.
- **Notificações e agendamento:** receivers com `goAsync()` e `finish()` em `finally`; reagendamento em boot, fuso, hora e atualização; fallback quando falta permissão de alarme exato; `enqueueUniqueWork(REPLACE)` com backoff; `onTimeout` do FGS tratado.
- **Startup:** EncryptedSharedPreferences `lazy` com `warmup` em `Dispatchers.IO`; Coil com cache de memória e de disco configurados; leituras de HTML da Steam com limite de bytes.
- **Crash local e backup:** `CrashReporter` encadeia o handler anterior e protege contra ciclos de `cause`; backup exclui as chaves ligadas ao Keystore (evita falha de decrypt ao restaurar).
- **Testes existentes de boa qualidade:** nomes descritivos, asserções reais, payloads reais nos testes de parse, 8 casos de borda para `resolveBestOffer`.
- **CI** com ktlint, detekt, testes unitários e build (o problema é o gatilho, DVO-001); processo de trabalho documentado (`WORKFLOW.md`, template de PR, CONTRIBUTING, SETUP_DEV).

## 6. Matriz de cobertura

Contagens aproximadas sobre os itens dos checklists da skill. "Não se aplica" inclui os itens de outras linguagens e de infraestrutura de servidor inexistente.

| Dimensão | Itens no checklist | Verificados | Não se aplica | Não verificável | Apontamentos |
| --- | --- | --- | --- | --- | --- |
| Arquitetura | 43 | 22 | 18 | 3 | ARQ-001..004 |
| Corretude | 18 | 14 | 3 | 1 | COR-001..011 |
| Qualidade de código | 6 | 5 | 0 | 1 | QLD-001..009 |
| Linguagens | 33 | 8 | 25 | 0 | LNG-001..002 |
| Segurança | 32 | 20 | 10 | 2 | SEG-001..009 |
| Privacidade | 18 | 10 | 6 | 2 | PRV-001..002 |
| Performance | 21 | 15 | 5 | 1 | PRF-001..007 |
| Confiabilidade | 14 | 10 | 4 | 0 | CNF-001..005 |
| Assíncrono | 17 | 12 | 5 | 0 | ASY-001..004 |
| Escalabilidade | 15 | 3 | 12 | 0 | — |
| Concorrência | 17 | 12 | 4 | 1 | CNC-001..002 |
| Sistema operacional | 23 | 12 | 9 | 2 | SOP-001 |
| Redes | 31 | 14 | 15 | 2 | RED-001..003 |
| Testes | 17 | 13 | 3 | 1 | TST-001..006 |
| Observabilidade | 17 | 6 | 10 | 1 | OBS-001..003 |
| Dados e APIs | 29 | 17 | 10 | 2 | DAD-001..005 |
| Frontend e acessibilidade | 26 | 15 | 9 | 2 | FRT-001..009 |
| IA/LLM | 24 | 0 | 24 | 0 | — |
| DevOps | 33 | 14 | 17 | 2 | DVO-001..003 |
| Operação | 14 | 3 | 11 | 0 | OPS-001 |
| Custo e sustentabilidade | 13 | 3 | 10 | 0 | — |
| Documentação | 14 | 10 | 4 | 0 | DOC-001..002 |
| Pessoas e processo | 15 | 9 | 4 | 2 | PRC-001 |

## 7. Observações fora do escopo

Nenhum item (revisão geral, todas as dimensões no escopo).

## 8. Descartados

| ID | Motivo informado |
| --- | --- |
| — | Nenhum descarte até aqui. Achados equivalentes encontrados por dimensões diferentes foram consolidados antes da publicação e estão indicados no campo "Dimensão e referência" de cada apontamento. |

## 9. Histórico de revisões do relatório

| Revisão | Data | Mudanças |
| --- | --- | --- |
| 1 | 2026-12-17 | Versão inicial (89 apontamentos; Q1–Q4 respondidas pelo usuário, Q5–Q13 como premissas) |
| 2 | 2026-12-23 | Aprovado pelo usuário sem alterações de severidade nem descartes; as premissas Q5–Q13 seguem valendo. Pedido de priorizar o plano pelo impacto ao usuário |

## 10. Próximo passo

Relatório aprovado. O plano de correções está em `plano.md`, aguardando aprovação (portão 2).
