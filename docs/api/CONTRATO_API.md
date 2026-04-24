# Contrato das APIs Consumidas — GameHunter

> Documentação detalhada dos contratos de request/response das principais APIs consumidas pelo app. Foco nos endpoints mais usados, com exemplos reais.

**Última atualização:** 24/04/2026

---

## Sumário

- [IsThereAnyDeal (ITAD)](#isthereanydeal-itad)
- [RAWG](#rawg)
- [Steam Store](#steam-store)
- [GG.deals](#ggdeals)
- [Modelos de Dados Principais](#modelos-de-dados-principais)
- [Tratamento de Erros](#tratamento-de-erros)

---

## IsThereAnyDeal (ITAD)

**Base URL:** `https://api.isthereanydeal.com/`  
**Autenticação:** `?key=<sua_chave>` em todas as requisições  
**Rate Limiting:** HTTP 429 → retry automático com backoff (1s, 2s, 4s; max 3 tentativas)

---

### `GET games/search/v1` — Buscar jogos

**Descrição:** Busca jogos pelo título, retorna lista com ID ITAD e metadados básicos.

**Request:**
```http
GET https://api.isthereanydeal.com/games/search/v1?title=Elden+Ring&results=20&key=SUA_CHAVE
```

**Response — 200 OK:**
```json
[
  {
    "id": "018d937f-590b-7177-0000-000000000000",
    "slug": "eldenring",
    "title": "Elden Ring",
    "type": "game",
    "mature": false
  }
]
```

---

### `POST games/prices/v3` — Preços por loja

**Descrição:** Retorna preços atuais de N jogos em todas as lojas disponíveis.

**Request:**
```http
POST https://api.isthereanydeal.com/games/prices/v3?country=BR&key=SUA_CHAVE
Content-Type: application/json

["018d937f-590b-7177-0000-000000000000"]
```

**Response — 200 OK:**
```json
[
  {
    "id": "018d937f-590b-7177-0000-000000000000",
    "deals": [
      {
        "shop": { "id": "steam", "name": "Steam" },
        "price": { "amount": 119.99, "amountInt": 11999, "currency": "BRL" },
        "regular": { "amount": 249.99, "amountInt": 24999, "currency": "BRL" },
        "cut": 52,
        "voucher": null,
        "flag": "H",
        "drm": ["steam"],
        "platforms": ["windows"],
        "timestamp": "2026-04-15T12:00:00Z",
        "expiry": null,
        "url": "https://store.steampowered.com/app/1245620/"
      }
    ]
  }
]
```

> **Flag values:** `"H"` = Historical Low, `"N"` = New Historical Low (novo mínimo), `"S"` = Store Low. Ausente = sem flag especial.

---

### `POST games/overview/v2` — Overview de preços

**Descrição:** Retorna o melhor preço atual e o menor preço histórico para N jogos. Usado para comparação rápida.

**Request:**
```http
POST https://api.isthereanydeal.com/games/overview/v2?country=BR&key=SUA_CHAVE
Content-Type: application/json

["018d937f-590b-7177-0000-000000000000"]
```

**Response — 200 OK:**
```json
{
  "prices": [
    {
      "id": "018d937f-590b-7177-0000-000000000000",
      "current": {
        "shop": { "id": "steam", "name": "Steam" },
        "price": { "amount": 119.99, "amountInt": 11999, "currency": "BRL" },
        "regular": { "amount": 249.99, "amountInt": 24999, "currency": "BRL" },
        "cut": 52,
        "flag": "H",
        "url": "https://store.steampowered.com/app/1245620/",
        "timestamp": "2026-04-15T12:00:00Z"
      },
      "lowest": {
        "shop": { "id": "steam", "name": "Steam" },
        "price": { "amount": 99.99, "amountInt": 9999, "currency": "BRL" },
        "regular": { "amount": 249.99, "amountInt": 24999, "currency": "BRL" },
        "cut": 60,
        "flag": null,
        "url": "https://store.steampowered.com/app/1245620/",
        "timestamp": "2025-11-25T00:00:00Z"
      }
    }
  ]
}
```

> ⚠️ **Atenção:** A resposta é um objeto `{"prices": [...]}`, **não** uma lista direta. Versões antigas do código interpretavam como lista e quebravam silenciosamente.

---

### `GET deals/v2` — Feed de deals

**Descrição:** Lista de deals ativos, paginada por offset.

**Request:**
```http
GET https://api.isthereanydeal.com/deals/v2?offset=0&limit=20&sort=trending&country=BR&key=SUA_CHAVE
```

**Response — 200 OK:**
```json
{
  "list": [
    {
      "id": "018d937f-590b-7177-0000-000000000000",
      "slug": "eldenring",
      "title": "Elden Ring",
      "type": "game",
      "mature": false,
      "deal": {
        "shop": { "id": "steam", "name": "Steam" },
        "price": { "amount": 119.99, "amountInt": 11999, "currency": "BRL" },
        "regular": { "amount": 249.99, "amountInt": 24999, "currency": "BRL" },
        "cut": 52,
        "voucher": null,
        "flag": "N",
        "url": "https://store.steampowered.com/app/1245620/",
        "timestamp": "2026-04-15T12:00:00Z"
      },
      "assets": {
        "banner300": "https://cdn.isthereanydeal.com/games/eldenring/banner300.jpg",
        "banner400": "https://cdn.isthereanydeal.com/games/eldenring/banner400.jpg",
        "banner600": "https://cdn.isthereanydeal.com/games/eldenring/banner600.jpg"
      }
    }
  ],
  "hasMore": true
}
```

---

### `GET games/info/v2` — Informações do jogo

**Descrição:** Informações completas de um jogo específico.

**Request:**
```http
GET https://api.isthereanydeal.com/games/info/v2?id=018d937f-590b-7177-0000-000000000000&key=SUA_CHAVE
```

**Response — 200 OK:**
```json
{
  "id": "018d937f-590b-7177-0000-000000000000",
  "slug": "eldenring",
  "title": "Elden Ring",
  "type": "game",
  "mature": false,
  "assets": {
    "banner300": "https://...",
    "banner400": "https://..."
  },
  "earlyAccess": false,
  "developers": [{ "id": "123", "name": "FromSoftware" }],
  "publishers": [{ "id": "456", "name": "Bandai Namco" }],
  "releaseDate": "2022-02-25",
  "tags": ["action", "rpg"],
  "appid": 1245620
}
```

---

### `POST lookup/id/shop/61/v1` — Resolver IDs Steam → ITAD UUID

**Descrição:** Converte IDs específicos de loja Steam em ITAD UUIDs. Usado para DLCs (`"app/X"`) e pacotes (`"sub/X"`). O Steam shop ID é sempre `61`.

**Request:**
```http
POST https://api.isthereanydeal.com/lookup/id/shop/61/v1?key=SUA_CHAVE
Content-Type: application/json

["app/1325200", "sub/123456", "app/1325201"]
```

**Response — 200 OK:**
```json
{
  "app/1325200": "abc12345-0000-0000-0000-000000000001",
  "sub/123456":  "abc12345-0000-0000-0000-000000000002",
  "app/1325201": null
}
```

> `null` indica que o ID não foi encontrado no catálogo do ITAD.

---

### `POST games/subs/v1` — Assinaturas

**Descrição:** Retorna serviços de assinatura (Game Pass, EA Play, etc.) que incluem o jogo.

**Request:**
```http
POST https://api.isthereanydeal.com/games/subs/v1?key=SUA_CHAVE
Content-Type: application/json

["018d937f-590b-7177-0000-000000000000"]
```

**Response — 200 OK:**
```json
[
  {
    "id": "018d937f-590b-7177-0000-000000000000",
    "subs": [
      {
        "service": { "id": "gamepass", "name": "PC Game Pass" },
        "url": "https://www.xbox.com/...",
        "info": "Disponível"
      }
    ]
  }
]
```

---

## RAWG

**Base URL:** `https://api.rawg.io/api/`

### `GET games` — Busca de jogo para obter RAWG ID

**Request:**
```http
GET https://api.rawg.io/api/games?search=Elden+Ring&key=SUA_CHAVE
```

**Response — 200 OK:**
```json
{
  "results": [
    {
      "id": 326243,
      "name": "Elden Ring",
      "released": "2022-02-25",
      "background_image": "https://media.rawg.io/...",
      "rating": 4.5
    }
  ]
}
```

---

## Steam Store

**Base URL:** `https://store.steampowered.com/`

### `GET api/appdetails` — Detalhes de um app (DLCs, package_groups)

**Request:**
```http
GET https://store.steampowered.com/api/appdetails?appids=1245620&cc=br&l=brazilian
```

**Response — 200 OK:**
```json
{
  "1245620": {
    "success": true,
    "data": {
      "type": "game",
      "name": "Elden Ring",
      "steam_appid": 1245620,
      "dlc": [1325200, 1325201, 1325202],
      "header_image": "https://cdn.akamai.steamstatic.com/...",
      "package_groups": [
        {
          "name": "default",
          "title": "Comprar Elden Ring",
          "subs": [
            {
              "packageid": 418570,
              "option_text": "Elden Ring - R$ 249,99",
              "percent_savings_text": " ",
              "percent_savings": 0,
              "is_free_license": false,
              "price_in_cents_with_discount": 24999
            },
            {
              "packageid": 553356,
              "option_text": "Elden Ring Shadow of the Erdtree Edition - R$ 374,99",
              "percent_savings_text": " ",
              "percent_savings": 0,
              "is_free_license": false,
              "price_in_cents_with_discount": 37499
            }
          ]
        }
      ]
    }
  }
}
```

---

## GG.deals

**Base URL:** `https://gg.deals/api/`  
**Autenticação:** API Key via header HTTP (gerenciada pelo `GgDealsApiKeyInterceptor`)

---

### `GET v1/prices/by-steam-app-id/` — Preços keyshop por Steam App ID

**Descrição:** Retorna preços de keyshops para múltiplos jogos/DLCs identificados por Steam App IDs.

**Request:**
```http
GET https://gg.deals/api/v1/prices/by-steam-app-id/?ids=1245620,1325200&region=br
X-Api-Key: SUA_CHAVE
```

**Response — 200 OK:**
```json
{
  "data": {
    "1245620": {
      "url": "https://gg.deals/game/elden-ring/",
      "prices": {
        "currency": "BRL",
        "currentRetail": "119.99",
        "currentKeyshops": "89.90",
        "historicalKeyshops": "72.00"
      }
    },
    "1325200": null
  }
}
```

> **Notas importantes:**
> - `null` indica que não há dados keyshop para aquele App ID.
> - Com `region=br`, a API pode retornar `currency=USD` para jogos sem listagem keyshop brasileira — esses casos são ignorados pelo `GgDealsMapper` (filtra apenas `currency == "BRL"`).
> - O campo `currentRetail` é o menor preço em loja oficial segundo a GG.deals; `currentKeyshops` é o menor preço em keyshops.
> - **Não suporta Sub IDs** (pacotes/edições Steam). Apenas Steam App IDs (jogos base e DLCs).

---

## Modelos de Dados Principais

### `ItadPriceDto` — Preços por loja

| Campo | Tipo | Descrição |
|---|---|---|
| `id` | `String` | ITAD UUID do jogo |
| `deals` | `List<ItadDealDto>` | Lista de ofertas por loja |

### `ItadDealDto`

| Campo | Tipo | Descrição |
|---|---|---|
| `shop` | `ItadShopRefDto` | Referência da loja (`id`, `name`) |
| `price` | `ItadAmountDto` | Preço atual (`amount`, `amountInt`, `currency`) |
| `regular` | `ItadAmountDto` | Preço regular |
| `cut` | `Int` | Percentual de desconto (0–100) |
| `flag` | `String?` | `"H"` = histórico baixo, `"N"` = novo histórico baixo, `"S"` = loja baixa |
| `voucher` | `String?` | Código de cupom, se houver |
| `url` | `String?` | URL direta da oferta |
| `timestamp` | `String?` | ISO 8601 da última atualização |

### `ItadOverviewDto`

| Campo | Tipo | Descrição |
|---|---|---|
| `id` | `String` | ITAD UUID |
| `current` | `ItadOverviewPriceDto?` | Melhor preço atual (loja mais barata hoje) |
| `lowest` | `ItadOverviewPriceDto?` | Menor preço histórico já registrado |

### `ItadGameInfoDto`

| Campo | Tipo | Descrição |
|---|---|---|
| `id` | `String` | ITAD UUID |
| `title` | `String` | Nome do jogo |
| `slug` | `String` | Slug para URL |
| `appid` | `Int?` | Steam App ID (se aplicável) |
| `assets` | `ItadAssetsDto?` | URLs de imagens (banner300, banner400, banner600) |
| `developers` | `List<ItadNamedEntityDto>` | Lista de desenvolvedores |
| `publishers` | `List<ItadNamedEntityDto>` | Lista de publicadoras |
| `releaseDate` | `String?` | Data de lançamento (YYYY-MM-DD) |

---

## Tratamento de Erros

O app não expõe erros de API diretamente ao usuário. A estratégia de tratamento por camada:

| Camada | Estratégia |
|---|---|
| Repositório (principal) | `try/catch` — em falha, retorna dados do cache Room |
| Repositório (enriquecimento) | `runCatching { }.getOrDefault(emptyList())` — falhas silenciosas |
| Worker background | `runCatching { }` em todo o `doWork()` → `Result.retry()` em falha |
| ViewModel | Atualiza `uiState.error` para exibir mensagem ao usuário |

**HTTP 429 (Rate Limit):** Interceptado pelo `RateLimitInterceptor` — retry automático com backoff exponencial (1s → 2s → 4s). Após 3 tentativas, propaga a exceção.

**HTTP 401 (Chave inválida):** A requisição falha, o repositório retorna vazio/erro. Na tela de Settings, a chave é validada antes de ser salva.

**Falha de rede:** `IOException` — o repositório tenta retornar dados do cache Room se disponíveis. Se não houver cache, `uiState.error` é preenchido.

**Steam Store sem resultado (`success: false`):** Tratado como lista vazia — seções de DLCs/pacotes não aparecem.
