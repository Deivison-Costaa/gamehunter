# Testes — GameHunter

> Atualizado na revisão geral de 2026-12 (v1.25.22). A versão anterior deste arquivo descrevia um projeto "sem testes
> reais"; hoje há mais de 350 testes de unidade na JVM, executados no CI a cada push.

## Como rodar

```bash
./gradlew testDebugUnitTest                      # toda a suíte de unidade (JVM, sem aparelho)
./gradlew :core:data:testDebugUnitTest --tests '*MigrationChainTest*'   # um módulo / uma classe
./gradlew detekt ktlintCheck                     # análise estática e formatação
./gradlew testDebugUnitTest detekt ktlintCheck assembleDebug --continue # o mesmo gate do CI
```

Os relatórios ficam em `<módulo>/build/test-results/testDebugUnitTest/*.xml`. Falha de teste e falha de detekt/ktlint
quebram o gate; o baseline do detekt (`detekt-baseline.xml` de cada módulo) só pode **diminuir**.

## Stack

| Ferramenta | Uso |
| --- | --- |
| JUnit 4 (`libs.junit`) | Executor |
| MockK | Dublês (`mockk(relaxed = true)` para dependências que o teste não observa) |
| `kotlinx-coroutines-test` | `runTest`, `UnconfinedTestDispatcher`, `Dispatchers.setMain` |
| `sqlite-jdbc` | SQLite em memória para testar as migrações do Room na JVM |

Não há Turbine nem JUnit Jupiter: foram removidos do catálogo por não terem uso. Para observar um `StateFlow` basta
ler `.value` com `UnconfinedTestDispatcher` (veja `HomeViewModelTest`).

## O que existe

| Módulo | Cobertura |
| --- | --- |
| `core:domain` | Regras de preço (`DealPricing`, `BestOfferResolver`, golden master), `CheckPriceAlertsUseCase`, `suspendRunCatching` |
| `core:data` | Repositórios (`GameRepositoryImpl`, `MyListRepositoryImpl`, `ApiKeyRepositoryImpl`, ...), paging sources, backup (`UserDataBackup*`), diagnóstico (`LogBuffer`, `CrashReporter`), **cadeia de migrações do Room** (`MigrationChainTest`, 9→23 contra os schemas exportados) |
| `core:network` | Interceptors (`RateLimitInterceptor`, `IgdbTokenAuthenticator`, chaves de API), mappers, `HltbEndpointResolver`, `toUserMessage` |
| `core:notifications` | `PriceAlertRunner` (dedup por ciclo, falhas parciais), `NextRunCalculator`, status da verificação |
| `core:ui` | `ContrastTest` (contraste WCAG AA dos tokens de cor), formatadores |
| `feature:game-detail`, `feature:home`, `feature:my-list` | ViewModels (`GameDetailViewModelTest`, `HomeViewModelTest`, `MyListViewModelTest`) |

Fora da suíte automática (roteiro manual em `docs/revisao/2026-12-17-geral/testes-manuais.md`): telas Compose,
TalkBack, ExoPlayer, notificações no aparelho, deep links, backup/transferência do Android.

## Convenções

- Nome do teste em português, descrevendo o comportamento.
- **Bug corrigido = teste que falha antes.** Refatoração = teste de caracterização antes de mexer.
- Nunca desabilitar nem relaxar uma asserção para passar; se o comportamento mudou de propósito, registre no commit.
- ViewModel: `Dispatchers.setMain(UnconfinedTestDispatcher())` no `@Before` e `resetMain()` no `@After`; repositórios
  como `mockk(relaxed = true)` e `Clock.fixed(...)` para o tempo.
- Migração nova: acrescente um caso em `MigrationChainTest` com linhas reais antes e depois (o teste da cadeia já
  compara o resultado de 9→última com o `*.json` exportado).
- Código novo que suspende usa `suspendRunCatching` (nunca `runCatching` puro) e, em `catch (Exception)`, relança
  `CancellationException` antes.

## Lacunas conhecidas

- Testes de UI (Compose) e instrumentados: só existe o `ExampleInstrumentedTest` de modelo.
- `SettingsViewModel`, `DealsViewModel` e `SearchViewModel` sem teste.
- Sem medição de cobertura nem teste de mutação.
