# Testes — Estado, Padrões e Plano

> Documento que descreve **o estado atual** dos testes (resumindo: bem baixo) e o **plano de cobertura** para os próximos meses. Toda a infra de teste (deps, runners) já está pronta — só falta escrever os testes.

**Última atualização:** 27/04/2026

---

## Sumário

- [Estado Atual](#estado-atual)
- [Stack de Testes Disponível](#stack-de-testes-disponível)
- [Tipos de Teste e Onde Aplicar](#tipos-de-teste-e-onde-aplicar)
- [Padrões Recomendados](#padrões-recomendados)
- [Templates Prontos](#templates-prontos)
- [Plano de Cobertura por Módulo](#plano-de-cobertura-por-módulo)
- [Como Rodar](#como-rodar)
- [Sinais de Alerta](#sinais-de-alerta)

---

## Estado Atual

| Tipo | Arquivos | Cobertura estimada |
|---|---|---|
| **Unit (JVM)** | 1 — `app/src/test/java/.../ExampleUnitTest.kt` (template gerado pelo Android Studio) | ~0% |
| **Instrumented (Android)** | 1 — `app/src/androidTest/java/.../ExampleInstrumentedTest.kt` (template) | ~0% |
| **UI (Compose)** | Nenhum | 0% |
| **Macrobenchmark** | Nenhum | — |

> ⚠️ **Conclusão honesta:** o projeto está em **v1.8.0 sem testes reais**. Todas as deps (MockK, Turbine, JUnit 5, coroutines-test, Espresso) já estão em `libs.versions.toml`, mas o investimento em testes ainda não aconteceu.

---

## Stack de Testes Disponível

Tudo já em `gradle/libs.versions.toml`:

| Lib | Versão | Para que serve |
|---|---|---|
| JUnit 4 | `4.13.2` | Tests legacy / instrumented |
| JUnit Jupiter (JUnit 5) | `5.11.0` | Tests JVM modernos |
| MockK | `1.13.13` | Mocks idiomáticos para Kotlin (suspend, objects, top-level) |
| Turbine | `1.1.0` | Testar Flows/StateFlow |
| coroutines-test | `1.9.0` | `runTest`, `TestDispatcher`, `advanceUntilIdle` |
| AndroidX JUnit | `1.2.1` | Runners para instrumented tests |
| Espresso | `3.6.1` | UI testing legacy (XML) |
| (Compose UI Test) | precisa adicionar `androidx.compose.ui:ui-test-junit4` | UI testing Compose |

---

## Tipos de Teste e Onde Aplicar

### 1. Unit Tests (JVM, sem Android)

**Localização:** `*/src/test/java/...`
**Onde aplicar:**
- ✅ `:core:domain` — modelos, lógica pura, validações
- ✅ `:core:network` — Mappers DTO → Domain
- ✅ `:core:data` — Repositórios (com MockK para DAOs e Services)
- ✅ ViewModels de qualquer feature

**Exemplos prioritários a escrever:**

| Arquivo | Por que testar |
|---|---|
| `ItadMapper.kt` (network) | Conversão crítica DTO → Domain; quebra silenciosamente se schema mudar |
| `GameRepositoryImpl.kt` (data) | 1109 linhas, 9 APIs orquestradas — alto risco |
| `NextRunCalculator.kt` (notifications) | Lógica de horário/timezone — fácil errar |
| `GgDealsMapper.kt` (network) | Filtro de moeda BRL crítico |
| `*ViewModel.kt` (cada feature) | Lógica de estado, paginação, filtros |

### 2. Instrumented Tests (Android)

**Localização:** `*/src/androidTest/java/...`
**Onde aplicar:**
- ✅ `:core:data` — DAOs do Room (queries reais contra SQLite)
- ✅ `:core:data` — DataStore (Preferences + EncryptedSharedPrefs)
- ✅ `:core:notifications` — WorkManager (`WorkManagerTestInitHelper`)

### 3. UI Tests (Compose)

**Localização:** `*/src/androidTest/java/...`
**Onde aplicar:**
- ✅ Cada `XxxScreen.kt` em estado Loading/Success/Error
- ✅ Fluxos críticos: salvar API key, configurar alerta, paginar deals

**Setup necessário:**
```toml
# libs.versions.toml
compose-ui-test-junit4 = { group = "androidx.compose.ui", name = "ui-test-junit4", version.ref = "compose-bom" }
compose-ui-test-manifest = { group = "androidx.compose.ui", name = "ui-test-manifest", version.ref = "compose-bom" }
```

### 4. Macrobenchmark / Baseline Profile

**Localização:** novo módulo `:benchmark`
**Onde aplicar:**
- Cold start, scroll de Deals, abertura do GameDetail (telas com cargas pesadas)
- Gera `baseline-prof.txt` que reduz cold start em ~15-30%

---

## Padrões Recomendados

### Estrutura AAA (Arrange-Act-Assert)

```kotlin
@Test
fun `getGame retorna cache quando válido`() = runTest {
    // Arrange
    val cached = GameEntity(id = "abc", title = "Hades", cachedAt = System.currentTimeMillis())
    coEvery { gameDao.getById("abc") } returns cached
    val repo = GameRepositoryImpl(itadApi, gameDao, /*...*/)

    // Act
    val result = repo.getGame("abc")

    // Assert
    assertEquals("Hades", result.title)
    coVerify(exactly = 0) { itadApi.getGameInfo(any()) } // não bate na rede
}
```

### Testando Flows com Turbine

```kotlin
@Test
fun `uiState emite Loading depois Success`() = runTest {
    val viewModel = HomeViewModel(repo)

    viewModel.uiState.test {
        assertEquals(UiState.Loading, awaitItem())
        viewModel.loadContent()
        val success = awaitItem() as UiState.Success
        assertEquals(20, success.data.popularDeals.size)
    }
}
```

### Mocking de suspend functions

```kotlin
coEvery { gameRepository.getGamePrices("abc") } returns listOf(price1, price2)
coEvery { gameRepository.getGame("abc") } throws IOException("offline")
```

### TestDispatcher para coroutines

```kotlin
class HomeViewModelTest {
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }
}
```

### Convenção de nomes

```
fun `<sujeito> <ação> <expectativa>`()

// Exemplos:
// `getGame retorna cache quando válido`
// `loadDeals emite erro quando ITAD retorna 401`
// `searchGames cancela busca anterior ao receber nova query`
```

---

## Templates Prontos

### Template — Repository Test (JVM, MockK)

```kotlin
class GameRepositoryImplTest {
    private val itadApi = mockk<ItadApiService>()
    private val gameDao = mockk<GameDao>(relaxed = true)
    private lateinit var repo: GameRepositoryImpl

    @Before
    fun setup() {
        repo = GameRepositoryImpl(itadApi, gameDao, /*...*/)
    }

    @Test
    fun `getGame busca da API quando cache expirado`() = runTest {
        coEvery { gameDao.getById("x") } returns expiredEntity
        coEvery { itadApi.getGameInfo("x") } returns sampleDto

        val result = repo.getGame("x")

        coVerify { itadApi.getGameInfo("x") }
        assertEquals(sampleDto.title, result.title)
    }
}
```

### Template — DAO Test (Android, Room in-memory)

```kotlin
@RunWith(AndroidJUnit4::class)
class SavedGameDaoTest {
    private lateinit var db: DealHunterDatabase
    private lateinit var dao: SavedGameDao

    @Before
    fun create() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, DealHunterDatabase::class.java).build()
        dao = db.savedGameDao()
    }

    @After
    fun close() = db.close()

    @Test
    fun insertAndGetAll() = runTest {
        dao.insert(testEntity)
        val all = dao.getAll().first()
        assertEquals(1, all.size)
    }
}
```

### Template — Compose UI Test

```kotlin
@RunWith(AndroidJUnit4::class)
class HomeScreenTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun exibeBannerQuandoApiKeyAusente() {
        composeRule.setContent {
            HomeScreen(uiState = HomeUiState(isApiKeyConfigured = false))
        }
        composeRule.onNodeWithText("Configure sua API Key").assertIsDisplayed()
    }
}
```

---

## Plano de Cobertura por Módulo

> Meta sugerida: **60% em core, 40% em features**. Priorizar lógica de negócio antes de UI.

| Módulo | Prioridade | Meta | Arquivos críticos |
|---|---|---|---|
| `:core:domain` | 🔴 Alta | 80% | UiState, AlertType, Game, Deal |
| `:core:network` | 🔴 Alta | 70% | Mappers (Itad, GgDeals, Steam, Epic) |
| `:core:data` | 🔴 Alta | 60% | GameRepositoryImpl, DAOs, ApiKeyDataStore |
| `:core:notifications` | 🟡 Média | 60% | NextRunCalculator, PriceAlertWorker |
| `:feature:game-detail` | 🟡 Média | 50% | ViewModel (1479 linhas de tela!) |
| `:feature:deals` | 🟡 Média | 50% | DealsPagingSource, FilterBottomSheet |
| `:feature:settings` | 🟡 Média | 40% | SettingsViewModel (validação de chaves) |
| Demais features | 🟢 Baixa | 30% | ViewModels e paths críticos |

---

## Como Rodar

```bash
# Todos os unit tests
./gradlew test

# Módulo específico
./gradlew :core:data:test
./gradlew :feature:home:test

# Instrumented (precisa device/emulador)
./gradlew connectedAndroidTest

# Cobertura (sem JaCoCo configurado ainda — adicionar como melhoria)
./gradlew testDebugUnitTestCoverage  # placeholder
```

### CI sugerido (GitHub Actions)

```yaml
# .github/workflows/ci.yml (proposta)
name: CI
on: [pull_request, push]
jobs:
  test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with: { distribution: temurin, java-version: '17' }
      - name: Cache Gradle
        uses: actions/cache@v4
        with:
          path: ~/.gradle/caches
          key: gradle-${{ hashFiles('**/*.gradle*', '**/libs.versions.toml') }}
      - run: ./gradlew lint detekt ktlintCheck test --no-daemon
```

---

## Sinais de Alerta

Sintomas de falta de testes que já apareceram no histórico (CHANGELOG):

| Bug em produção | Teste que teria pego |
|---|---|
| `getOverview` desserializando lista direta em vez de `{prices: [...]}` (v1.7.0) | Mapper test do `ItadOverviewDto` |
| `enrichDealsWithKeyshopPrice` cruzando moedas diferentes (v1.7.3) | Test do `GgDealsMapper` com `currency=USD` mockada |
| `PriceAlertWorker` ocultando jogos sem desconto ativo (v1.7.3) | Worker test com cenário "preço caiu mas sem flag" |

Esses são exemplos concretos de **dor real** que testes mitigariam — uma boa âncora para começar.

---

## Veja também

- [BUILD_VARIANTS.md](./BUILD_VARIANTS.md) — Configurações de build
- [DEPLOY.md](./DEPLOY.md) — Pipeline de release
- [../CONTRIBUTING.md](../CONTRIBUTING.md) — Checklist de PR (inclui rodar testes)
- [../ROADMAP.md](../ROADMAP.md) — Trilha D (qualidade)
