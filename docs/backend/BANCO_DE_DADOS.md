# Banco de Dados — GameHunter

**SGBD:** SQLite via Room 2.6.1  
**Arquivo do banco:** `dealhunter.db` (diretório privado do app)  
**Versão atual:** 20  
**exportSchema:** `true` — JSONs em `core/data/schemas/`  
**FK constraints:** habilitados via `PRAGMA foreign_keys=ON` em `RoomDatabase.Callback.onOpen`  
**Última atualização:** 13/05/2026

---

## Sumário

- [Diagrama Entidade-Relacionamento](#diagrama-entidade-relacionamento)
- [Descrição das Tabelas](#descrição-das-tabelas)
- [Índices e Performance](#índices-e-performance)
- [Migrations](#migrations)
- [Convenções Adotadas](#convenções-adotadas)
- [Queries Relevantes](#queries-relevantes)

---

## Diagrama Entidade-Relacionamento

```mermaid
erDiagram
    games {
        string id PK
        string title
        string coverUrl
        string developer
        string publisher
        string shortDescription
        string description
        string genres
        string tags
        int rawgId
        int igdbId
        int steamAppId
        float criticScore
        string criticTier
        int steamScore
        string steamText
        string minimumRequirements
        string recommendedRequirements
        int steamReviewCount
        string screenshotUrls
        string trailerUrls
        string trailers
        long releaseDate
        long cachedAt
    }

    deals {
        string id PK
        string gameId FK
        float salePrice
        float normalPrice
        float savings
        string storeName
        string storeId
        string dealUrl
        boolean isATL
        boolean isFree
        boolean isHot
        string currency
        string voucher
    }

    saved_games {
        string id PK
        string gameId
        string title
        string prices
        string allTimeLow
        string personalNote
        long savedAt
        string localCoverPath
        string tags
        float keyshopPrice
        string keyshopCurrency
        boolean ignoreKeyshopFromBestPrice
    }

    wishlist {
        string id PK
        string gameId
        string title
        float targetPrice
        float currentPrice
        float regularPrice
        string alertChannels
        long addedAt
        long lastAlertAt
        boolean isActive
    }

    price_history {
        long id PK
        string gameId FK
        string storeId
        float price
        long recordedAt
    }

    price_alerts {
        string gameId PK
        string alertType
        float threshold
        string storeIds
        boolean isEnabled
        long createdAt
    }

    alert_log {
        long id PK
        string gameId
        string gameName
        float currentPrice
        string channels
        long sentAt
        string storeName
        string alertType
        float threshold
        float discount
        string dealUrl
    }

    search_history {
        long id PK
        string query
        long searchedAt
    }

    games ||--o{ deals : "tem"
    games ||--o{ price_history : "tem"
    games ||--|| price_alerts : "tem"
```

---

## Descrição das Tabelas

### `games`

**Descrição:** Cache de informações de jogos obtidas via ITAD (`games/info/v2`) e enriquecidas com RAWG/IGDB. Funciona como fonte de verdade local para metadados.

| Coluna | Tipo | Nulo | Descrição |
|---|---|---|---|
| `id` | `TEXT` | Não | ITAD UUID do jogo (PK) |
| `title` | `TEXT` | Não | Nome do jogo |
| `coverUrl` | `TEXT` | Sim | URL da imagem de capa |
| `developer` | `TEXT` | Sim | Nome do desenvolvedor |
| `publisher` | `TEXT` | Sim | Nome da publicadora |
| `shortDescription` | `TEXT` | Não | Tagline curto da página Steam (`short_description` do `api/appdetails`, `l=brazilian`) |
| `description` | `TEXT` | Não | HTML cru do `detailed_description` Steam — parseado em blocos texto+imagem na UI |
| `rawgId` | `INTEGER` | Sim | ID no RAWG (para buscar screenshots) |
| `igdbId` | `INTEGER` | Sim | ID no IGDB (para buscar trailers) |
| `steamAppId` | `INTEGER` | Sim | App ID no Steam (para DLCs/pacotes) |
| `criticScore` | `REAL` | Sim | Nota média (OpenCritic) |
| `criticTier` | `TEXT` | Não | Tier: MIGHTY/STRONG/FAIR/WEAK/UNKNOWN |
| `steamScore` | `INTEGER` | Sim | % de reviews positivas (ITAD) — complementado por `SteamUserReviews` efêmero |
| `steamText` | `TEXT` | Sim | Label textual derivado do score (ex: "Muito Positivo") |
| `minimumRequirements` | `TEXT` | Não | Texto dos requisitos mínimos extraído de `pc_requirements.minimum` do `api/appdetails` (HTML strippado) |
| `recommendedRequirements` | `TEXT` | Não | Texto dos requisitos recomendados extraído de `pc_requirements.recommended` (HTML strippado) |
| `steamReviewCount` | `INTEGER` | Sim | Total de reviews (ITAD) |
| `screenshotUrls` | `TEXT` | Não | JSON de lista de URLs de screenshots |
| `releaseDate` | `TEXT` | Sim | Data de lançamento (ISO 8601) |
| `cachedAt` | `INTEGER` | Não | Epoch ms — usado para invalidar cache (TTL 30 min) |

---

### `deals`

**Descrição:** Ofertas de jogos por loja. Populada pelo `DealsPagingSource` via `GET /deals/v2`. Limpa periodicamente (`deleteOlderThan`).

| Coluna | Tipo | Nulo | Descrição |
|---|---|---|---|
| `id` | `TEXT` | Não | ID composto (gameId + storeId) (PK) |
| `gameId` | `TEXT` | Não | ITAD UUID do jogo (FK → games) |
| `salePrice` | `REAL` | Não | Preço atual com desconto |
| `normalPrice` | `REAL` | Não | Preço regular sem desconto |
| `savings` | `REAL` | Não | Percentual de desconto (0–100) |
| `storeName` | `TEXT` | Não | Nome da loja (ex: "Steam", "GOG") |
| `storeId` | `TEXT` | Não | ID interno da loja no ITAD |
| `dealUrl` | `TEXT` | Sim | URL direta para a oferta |
| `isATL` | `INTEGER` | Não | 1 se é o menor preço histórico de todos os tempos |
| `isFree` | `INTEGER` | Não | 1 se é gratuito |
| `isHot` | `INTEGER` | Não | 1 se flag == "N" (novo mínimo histórico) |
| `currency` | `TEXT` | Sim | Código da moeda (ex: "BRL") |
| `voucher` | `TEXT` | Sim | Código de cupom, se aplicável |

---

### `saved_games`

**Descrição:** Jogos salvos pelo usuário em "Minha Lista". Contém snapshot de preços no momento do salvamento para consulta offline.

| Coluna | Tipo | Nulo | Descrição |
|---|---|---|---|
| `id` | `TEXT` | Não | ITAD UUID (PK) |
| `gameId` | `TEXT` | Não | ITAD UUID (mesmo valor de id) |
| `title` | `TEXT` | Não | Nome do jogo |
| `developer` | `TEXT` | Sim | Desenvolvedor |
| `description` | `TEXT` | Sim | Descrição |
| `coverUrl` | `TEXT` | Sim | URL da capa |
| `prices` | `TEXT` | Sim | JSON de `List<Price>` (snapshot) |
| `allTimeLow` | `TEXT` | Sim | JSON de `AllTimeLow` |
| `criticScore` | `REAL` | Sim | Nota crítica |
| `criticTier` | `TEXT` | Sim | Tier crítico |
| `personalNote` | `TEXT` | Sim | Nota pessoal do usuário |
| `savedAt` | `INTEGER` | Não | Epoch ms — data em que foi salvo |
| `localCoverPath` | `TEXT` | Sim | Caminho local da capa baixada |
| `tags` | `TEXT` | Sim | JSON de lista de tags do usuário |
| `keyshopPrice` | `REAL` | Sim | Preço keyshop (GG.deals) no momento do salvamento |
| `keyshopCurrency` | `TEXT` | Sim | Código da moeda do preço keyshop (ex: `"BRL"`) |
| `keyshopUpdatedAt` | `INTEGER` | Não | Epoch millis da última consulta do preço keyshop (0 = nunca); o alerta só usa keyshop com até 24h |
| `ignoreKeyshopFromBestPrice` | `INTEGER` | Não | `1` se o usuário optou por não usar preço keyshop como destaque nos cards |

---

### `wishlist`

**Descrição:** Lista de desejos com configuração de alertas de preço por jogo.

| Coluna | Tipo | Nulo | Descrição |
|---|---|---|---|
| `id` | `TEXT` | Não | UUID gerado localmente (PK) |
| `gameId` | `TEXT` | Não | ITAD UUID do jogo |
| `title` | `TEXT` | Não | Nome do jogo |
| `targetPrice` | `REAL` | Sim | Preço-alvo para alertar |
| `currentPrice` | `REAL` | Sim | Preço atual (atualizado pelo Worker) |
| `regularPrice` | `REAL` | Sim | Preço sem desconto |
| `alertChannels` | `TEXT` | Sim | JSON de `List<AlertChannel>` (PUSH/EMAIL/WHATSAPP) |
| `addedAt` | `INTEGER` | Não | Epoch ms |
| `lastAlertAt` | `INTEGER` | Sim | Epoch ms do último alerta enviado |
| `isActive` | `INTEGER` | Não | 1 se o alerta está ativo |

---

### `price_history`

**Descrição:** Histórico de preços por jogo e loja. Usado para o gráfico de histórico na tela de detalhe.

| Coluna | Tipo | Nulo | Descrição |
|---|---|---|---|
| `id` | `INTEGER` | Não | Autoincrement (PK) |
| `gameId` | `TEXT` | Não | ITAD UUID do jogo (FK → games) |
| `storeId` | `TEXT` | Não | ID da loja |
| `price` | `REAL` | Não | Preço registrado |
| `recordedAt` | `INTEGER` | Não | Epoch ms do registro |

---

### `price_alerts`

**Descrição:** Configuração de alerta de preço por jogo. Um registro por jogo. Complementa o alerta global configurado em `PriceAlertPreferences`.

| Coluna | Tipo | Nulo | Descrição |
|---|---|---|---|
| `gameId` | `TEXT` | Não | ITAD UUID do jogo (PK) |
| `alertType` | `TEXT` | Não | PERCENTAGE ou MAX_PRICE |
| `threshold` | `REAL` | Não | Valor limite (% de desconto ou preço máximo) |
| `storeIds` | `TEXT` | Sim | JSON de lojas específicas (null = todas) |
| `isEnabled` | `INTEGER` | Não | 1 se ativo |
| `createdAt` | `INTEGER` | Não | Epoch ms |

---

### `alert_log`

**Descrição:** Log de alertas enviados. Usado para evitar spam (janela de dedup de 22h) e exibir histórico.

| Coluna | Tipo | Nulo | Descrição |
|---|---|---|---|
| `id` | `INTEGER` | Não | Autoincrement (PK) |
| `gameId` | `TEXT` | Não | ITAD UUID do jogo |
| `gameName` | `TEXT` | Não | Nome do jogo |
| `currentPrice` | `REAL` | Não | Preço no momento do alerta |
| `channels` | `TEXT` | Sim | JSON dos canais usados |
| `sentAt` | `INTEGER` | Não | Epoch ms |
| `storeName` | `TEXT` | Sim | Loja que disparou o alerta |
| `alertType` | `TEXT` | Sim | PERCENTAGE ou MAX_PRICE |
| `threshold` | `REAL` | Sim | Limiar configurado |
| `discount` | `REAL` | Sim | Desconto no momento |
| `dealUrl` | `TEXT` | Sim | URL da oferta |

---

### `search_history`

**Descrição:** Histórico de buscas do usuário exibido na tela de Search.

| Coluna | Tipo | Nulo | Descrição |
|---|---|---|---|
| `id` | `INTEGER` | Não | Autoincrement (PK) |
| `query` | `TEXT` | Não | Texto buscado |
| `searchedAt` | `INTEGER` | Não | Epoch ms |

---

### `hltb_cache` (v1.9.0+)

**Descrição:** Cache local de respostas do HowLongToBeat (feature opt-in B.3). TTL 30 dias.

| Coluna | Tipo | Nulo | Descrição |
|---|---|---|---|
| `queryNorm` | `TEXT` | Não | PK — query normalizada (`trim().lowercase()`) |
| `matchedName` | `TEXT` | Não | Nome do jogo que a HLTB retornou (exibido como atribuição na UI) |
| `releaseYear` | `INTEGER` | Sim | Ano de lançamento retornado pela HLTB (`null` se HLTB não tem) |
| `mainHours` | `REAL` | Sim | Tempo Main Story em horas. `null` = sem dados (≠ 0h) |
| `mainPlusHours` | `REAL` | Sim | Tempo Main + Sides em horas. `null` = sem dados |
| `completionistHours` | `REAL` | Sim | Tempo 100% em horas. `null` = sem dados |
| `confidence` | `REAL` | Não | Similaridade Levenshtein (0.0..1.0) entre query e `matchedName` |
| `fetchedAt` | `INTEGER` | Não | Epoch ms — base para TTL de 30 dias |

---

### `event_calendar_cache` (v1.11.0+)

**Descrição:** Cache local do JSON de calendário de promoções (feature C.12). TTL 24h. Single-row (chave fixa `"default"`); o payload inteiro é armazenado como string crua, então futuras adições de campos no JSON não exigem nova migration.

| Coluna | Tipo | Nulo | Descrição |
|---|---|---|---|
| `cacheKey` | `TEXT` | Não | PK — sempre `"default"` (single-row) |
| `payload` | `TEXT` | Não | JSON cru retornado pelo endpoint remoto |
| `fetchedAt` | `INTEGER` | Não | Epoch ms — base para TTL de 24h |

---

## Índices e Performance

Room cria índices automaticamente para PKs. Índices adicionais relevantes:

| Tabela | Colunas indexadas | Justificativa |
|---|---|---|
| `games` | `cachedAt` | Limpeza de cache por TTL (`deleteCachedBefore`) |
| `deals` | `gameId` | Joins frequentes com outros dados do jogo |
| `price_history` | `gameId` | Consulta de histórico por jogo |
| `saved_games` | `savedAt` | Ordenação da lista por data de salvamento |
| `wishlist` | `isActive` | Filtro de alertas ativos no Worker |
| `alert_log` | `gameId`, `sentAt` | Dedup de alertas (janela 22h por jogo) |

---

## Migrations

**Ferramenta:** Room Migrations (manual)  
**Localização das migrations:** `DatabaseModule.kt` em `core/data/src/main/java/.../di/`  
**`exportSchema`:** `true` — schemas JSON versionados em `core/data/schemas/`  
**Fallback:** `fallbackToDestructiveMigrationFrom(1, 2, 3)` — instalações muito antigas (v1-v3) têm o banco recriado; v4+ sempre têm migration explícita.

### Histórico de migrations

| De → Para | Data | Mudança |
|---|---|---|
| v1-v3 → qualquer | — | Wipe destrutivo (instalações muito antigas sem migrations rastreáveis) |
| v4 → v5 | 2026-04-18 | `saved_games`: adição das colunas `keyshopPrice REAL` e `keyshopCurrency TEXT` (preços de keyshops GG.deals) |
| v21 → v22 | 2026-12-23 | `saved_games`: adição de `keyshopUpdatedAt INTEGER NOT NULL DEFAULT 0` |
| v5 → v6 | 2026-04-18 | `saved_games`: adição da coluna `ignoreKeyshopFromBestPrice INTEGER NOT NULL DEFAULT 0` (opt-out de keyshop por jogo) |
| v6 → v7 | 2026-04-27 | `hltb_cache`: criação da tabela (cache de tempos do HowLongToBeat). PK = `queryNorm`. Tabelas existentes intactas |
| v7 → v8 | 2026-04-28 | `event_calendar_cache`: criação da tabela (cache do JSON do calendário de promoções). PK = `cacheKey`. TTL 24h. Tabelas existentes intactas |
| v8 → v9 | 2026-05-11 | `deals`: recriação da tabela com `FOREIGN KEY(gameId) REFERENCES games(id) ON DELETE CASCADE`. Deals órfãos (sem game correspondente) são descartados na migration. Índice `index_deals_gameId` criado. |
| v9 → v10 | 2026-05-12 | `games`: `ALTER TABLE games ADD COLUMN releaseDate INTEGER` |
| v10 → v11 | 2026-05-12 | `games`: `UPDATE games SET cachedAt = 0` — força refetch global para popular `releaseDate` em todos os registros |
| v11 → v12 | 2026-05-12 | `games`: `UPDATE games SET cachedAt = 0 WHERE developer = ''` — marca entidades parciais (inseridas por deal-enrichment sem dados completos) como expiradas |
| v12 → v13 | 2026-05-12 | `games`: `ALTER TABLE games ADD COLUMN trailers TEXT NOT NULL DEFAULT '[]'` |
| v13 → v14 | 2026-05-12 | `games`: `UPDATE games SET screenshotUrls = '[]', trailers = '[]' WHERE steamAppId IS NOT NULL` — força refetch de mídia via página da loja Steam com `l=english` (fix do campo `movies[]` ausente na resposta `l=brazilian`) |
| v14 → v15 | 2026-05-13 | `games`: `ALTER TABLE games ADD COLUMN shortDescription TEXT NOT NULL DEFAULT ''` |
| v15 → v16 | 2026-05-13 | `games`: `UPDATE games SET shortDescription = ''` — força re-fetch com `l=brazilian` (fix de idioma) |
| v16 → v17 | 2026-05-13 | `games`: adiciona `steamScore INTEGER`, `steamText TEXT`, `steamReviewCount INTEGER`; `UPDATE games SET cachedAt = 0` para popular novos campos via refetch ITAD |
| v17 → v18 | 2026-05-13 | `games`: `UPDATE games SET description = ''` — re-fetch como HTML cru para permitir renderização de imagens no "Sobre o jogo" |
| v18 → v19 | 2026-05-13 | `games`: `UPDATE games SET description = '' WHERE steamAppId IS NOT NULL` — corrige description corrompida por `fetchSteamMedia` que stripava HTML |
| v19 → v20 | 2026-05-13 | `games`: adiciona `minimumRequirements TEXT`, `recommendedRequirements TEXT`; `UPDATE games SET cachedAt = 0 WHERE steamAppId IS NOT NULL` para popular novos campos |

---

## Convenções Adotadas

- Nomes de tabelas: `snake_case`, singular — ex: `saved_games`, `price_history`
- Entidades Kotlin: `PascalCase` + sufixo `Entity` — ex: `GameEntity`, `DealEntity`
- Chave primária: sempre `id` (TEXT para UUIDs externos, INTEGER AUTOINCREMENT para logs)
- Soft delete: não utilizado — registros são deletados fisicamente
- Campos JSON: colunas `TEXT` com `TypeConverter` para serialização/deserialização com `kotlinx.serialization` — ex: `prices`, `alertChannels`, `tags`
- Timestamps: armazenados como `INTEGER` (epoch em milissegundos), convertidos para `Instant` no domínio
- Enums: armazenados como `TEXT` (string do nome do enum)

---

## Queries Relevantes

### Buscar jogos salvos com preços — ordenado por data

```kotlin
// SavedGameDao
@Query("SELECT * FROM saved_games ORDER BY savedAt DESC")
fun getAll(): Flow<List<SavedGameEntity>>
```

### Alertas ativos para verificação no Worker

```kotlin
// WishlistDao
@Query("SELECT * FROM wishlist WHERE isActive = 1")
suspend fun getActiveAlerts(): List<WishlistEntity>
```

### Deals paginados com filtro de desconto mínimo

```kotlin
// DealDao
@Query("""
    SELECT * FROM deals 
    WHERE savings >= :minDiscount
    ORDER BY savings DESC
""")
fun getAllPaged(minDiscount: Float): PagingSource<Int, DealEntity>
```

### Limpar histórico de preços antigo (> 90 dias)

```kotlin
// PriceHistoryDao
@Query("DELETE FROM price_history WHERE recordedAt < :cutoff")
suspend fun deleteOlderThan(cutoff: Long)
```

### Log de alertas por jogo nas últimas 22 horas (dedup)

```kotlin
// AlertLogDao
@Query("SELECT COUNT(*) FROM alert_log WHERE gameId = :gameId AND sentAt > :since")
suspend fun countByGame(gameId: String, since: Long): Int
```

### Atualizar preço keyshop de um jogo salvo

```kotlin
// SavedGameDao
@Query("UPDATE saved_games SET keyshopPrice = :price, keyshopCurrency = :currency, keyshopUpdatedAt = :updatedAt WHERE gameId = :gameId")
suspend fun updateKeyshopPrice(gameId: String, price: Double?, currency: String?)
```

### Atualizar preferência de keyshop por jogo

```kotlin
// SavedGameDao
@Query("UPDATE saved_games SET ignoreKeyshopFromBestPrice = :ignore WHERE gameId = :gameId")
suspend fun updateIgnoreKeyshop(gameId: String, ignore: Boolean)
```
