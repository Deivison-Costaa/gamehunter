# APIs Externas Consumidas — GameHunter

> Documentação de todos os endpoints de APIs externas consumidos pelo app. O GameHunter não expõe nenhuma API própria — apenas consome APIs de terceiros.

**Última atualização:** 24/04/2026

---

## Sumário de APIs

| API | Base URL | Auth | Cliente OkHttp |
|---|---|---|---|
| [IsThereAnyDeal](#isthereanydeal-itad) | `https://api.isthereanydeal.com/` | API Key (query param) | `"itad"` |
| [RAWG](#rawg) | `https://api.rawg.io/api/` | API Key (query param) | `"rawg"` |
| [IGDB](#igdb--twitch) | `https://api.igdb.com/v4/` | Client-ID + Bearer | `"igdb"` |
| [Steam API](#steam-api) | `https://api.steampowered.com/` | API Key (query param) | `"steam"` |
| [Steam Store](#steam-store) | `https://store.steampowered.com/` | Nenhuma | `"steamStore"` |
| [OpenCritic](#opencritic) | `https://api.opencritic.com/api/` | Nenhuma | `"default"` |
| [Epic Games Store](#epic-games-store) | `https://store-site-backend-static.ak.epicgames.com/` | Nenhuma | `"default"` |
| [FreeToGame](#freetogame) | `https://www.freetogame.com/api/` | Nenhuma | `"default"` |
| [GamerPower](#gamerpower) | `https://www.gamerpower.com/api/` | Nenhuma | `"default"` |
| [GG.deals](#ggdeals) | `https://gg.deals/api/` | API Key (header) | `"ggDeals"` |

---

## IsThereAnyDeal (ITAD)

**Arquivo de serviço:** `core/network/src/main/java/com/dealhunter/app/core/network/service/ItadApiService.kt`  
**Autenticação:** Query param `?key=<itad_key>` adicionado automaticamente pelo `ApiKeyInterceptor`

| Método | Endpoint | Parâmetros relevantes | Uso no app |
|---|---|---|---|
| `GET` | `games/search/v1` | `title`, `results=20` | Busca de jogos por título |
| `POST` | `games/prices/v3` | Body: `List<String>` (IDs), `country="BR"`, `deals`, `shops`, `vouchers` | Preços atuais por loja para N jogos |
| `POST` | `games/overview/v2` | Body: `List<String>` (IDs), `country="BR"` | Overview de preços (atual + menor histórico) para N jogos |
| `GET` | `deals/v2` | `offset`, `limit=20`, `sort="trending"`, `shops`, `country="BR"`, `vouchers` | Feed paginado de deals |
| `GET` | `games/info/v2` | `id` (ITAD UUID) | Informações completas de um jogo |
| `POST` | `games/historylow/v1` | Body: `List<String>`, `country="BR"` | Menor preço histórico (all-time low) de N jogos |
| `POST` | `games/storelow/v2` | Body: `List<String>`, `country="BR"` | Menor preço histórico por loja de N jogos |
| `GET` | `games/history/v2` | `id`, `country="BR"` | Histórico completo de alterações de preço |
| `POST` | `games/subs/v1` | Body: `List<String>` | Serviços de assinatura que incluem o jogo (Game Pass, EA Play) |
| `GET` | `games/lookup/v1` | `appid` (Steam App ID) | Converte Steam App ID em ITAD UUID |
| `POST` | `lookup/id/shop/{shopId}/v1` | Path: `shopId=61`, Body: `List<String>` (ex: `["sub/123","app/456"]`) | Converte IDs de loja Steam em ITAD UUIDs (batch) |
| `GET` | `games/bundles/v2` | `id`, `country="BR"` | Bundles ativos que incluem o jogo |
| `GET` | `service/shops/v1` | — | Lista de todas as lojas disponíveis no ITAD |
| `GET` | `stats/most-popular/v1` | `offset=0`, `limit=100` | Jogos mais populares por watchlist + coleção |

> **Nota sobre IDs:** O ITAD usa UUIDs próprios. O Steam shop ID é `61`. Para converter IDs Steam (`sub/X` = pacote, `app/X` = jogo/DLC) em ITAD UUIDs, use `POST lookup/id/shop/61/v1`.

---

## RAWG

**Arquivo de serviço:** `core/network/src/main/java/com/dealhunter/app/core/network/service/RawgApiService.kt`  
**Autenticação:** Query param `?key=<rawg_key>` (opcional — sem key funciona com limite reduzido)

| Método | Endpoint | Parâmetros relevantes | Uso no app |
|---|---|---|---|
| `GET` | `games` | `search`, `key` | Busca de jogos por título (para enriquecimento de metadados) |
| `GET` | `games/{id}` | `key` | Detalhes de um jogo (descrição, gênero, desenvolvedor) |
| `GET` | `games/{id}/screenshots` | `key` | Screenshots do jogo |
| `GET` | `games/{id}/movies` | `key` | Trailers do jogo |

---

## IGDB / Twitch

**Arquivo de serviço:** `core/network/src/main/java/com/dealhunter/app/core/network/service/IgdbApiService.kt`  
**Autenticação:** Headers `Client-ID` + `Authorization: Bearer <token>` adicionados pelo `IgdbAuthInterceptor`  
**Formato de request:** Corpo em texto plano (query IGDB)

| Método | Endpoint | Body (IGDB Query) | Uso no app |
|---|---|---|---|
| `POST` | `games` | `fields name,cover; where id = X;` | Dados de um jogo específico |
| `POST` | `screenshots` | `fields url; where game = X; limit 10;` | Screenshots de um jogo |
| `POST` | `game_videos` | `fields video_id,name; where game = X;` | IDs de vídeos YouTube do jogo |

---

## Steam API

**Arquivo de serviço:** `core/network/src/main/java/com/dealhunter/app/core/network/service/SteamApiService.kt`  
**Autenticação:** Query param `?key=<steam_key>` (opcional)

| Método | Endpoint | Parâmetros relevantes | Uso no app |
|---|---|---|---|
| `GET` | `ISteamUser/GetPlayerSummaries/v2/` | `key`, `steamids` | Dados de perfil Steam do jogador |
| `GET` | `ISteamUserStats/GetPlayerAchievements/v0001/` | `key`, `steamid`, `appid` | Conquistas do jogador em um jogo |
| `GET` | `ISteamNews/GetNewsForApp/v0002/` | `appid`, `count`, `maxlength` | Notícias recentes de um jogo |

---

## Steam Store

**Arquivo de serviço:** `core/network/src/main/java/com/dealhunter/app/core/network/service/SteamStoreApiService.kt`  
**Autenticação:** Nenhuma (API pública)  
**Rate Limiting:** Sujeito a throttle — tratado pelo `RateLimitInterceptor`

| Método | Endpoint | Parâmetros relevantes | Uso no app |
|---|---|---|---|
| `GET` | `/` | `cc="br"`, `l="brazilian"` | HTML da página inicial da Steam Store — scraping via regex para obter banner do evento principal (`clusters/frontpage/page_bg_mobile`) |
| `GET` | `api/appdetails` | `appids` (único), `cc="br"`, `l="english"` (mídia) / `l="brazilian"` (descrições) | Detalhes de um app: DLCs, package_groups, `short_description`, `detailed_description`, `pc_requirements` (mínimos/recomendados — retorna `[]` quando não há, `{minimum, recommended}` quando há), screenshots. `l=english` garante `movies[]`; `l=brazilian` retorna descrições e requisitos localizados |
| `GET` | `api/packagedetails` | `packageids` (único), `cc="br"` | Detalhes de um pacote/edição Steam |
| `GET` | `app/{appId}/` | `cc="br"`, `l="english"` | HTML da página da loja — scraping para trailers DASH/HLS via `gamehighlight_desktopcarousel[data-props]` |
| `GET` | `appreviews/{appId}` | `json=1`, `filter=all`, `purchase_type=steam`, `language=all`\|`brazilian`, `filter_offtopic_activity=1`, `num_per_page=0` | Avaliações de usuários — retorna `query_summary` com `review_score` (1-9), `total_positive`, `total_reviews`. Chamadas paralelas para `language=all` (global) e `language=brazilian` (pt-BR). `purchase_type=steam` exclui chaves de terceiros; `filter_offtopic_activity=1` exclui review bombs. Resultado mapeado para `SteamUserReviews` (efêmero, não persistido no Room) |

> ⚠️ **Limitação:** Os endpoints `appdetails` e `packagedetails` **não suportam batch** — cada chamada aceita apenas um `appid`/`packageid`. Para N DLCs, são realizadas N chamadas com `Semaphore(5)` + `delay(100ms)` para evitar throttle.

> ⚠️ **Scraping HTML:** `getStoreFrontpage` e `getAppStorePage` retornam `ResponseBody` (HTML bruto). A extração usa `Regex` e pode quebrar se a Steam alterar o formato.

> ℹ️ **`appreviews` — reviews recentes:** o campo `query_summary` sempre reflete o total acumulado independentemente de `filter=recent`. Não há forma pública de obter o sumário de reviews "recentes" separado via esta API.

---

## OpenCritic

**Arquivo de serviço:** `core/network/src/main/java/com/dealhunter/app/core/network/service/OpenCriticApiService.kt`  
**Autenticação:** Nenhuma

| Método | Endpoint | Parâmetros relevantes | Uso no app |
|---|---|---|---|
| `GET` | `game/search` | `criteria` (nome do jogo) | Busca de jogo no OpenCritic para obter ID |
| `GET` | `game/{id}` | — | Score e tier do jogo (MIGHTY/STRONG/FAIR/WEAK) |

---

## Epic Games Store

**Arquivo de serviço:** `core/network/src/main/java/com/dealhunter/app/core/network/service/EpicFreeGamesApiService.kt`  
**Autenticação:** Nenhuma

| Método | Endpoint | Parâmetros relevantes | Uso no app |
|---|---|---|---|
| `GET` | `freeGamesPromotions` | `locale="pt-BR"`, `country="BR"`, `allowCountries="BR"` | Jogos gratuitos atuais e próximos da Epic |

---

## FreeToGame

**Arquivo de serviço:** `core/network/src/main/java/com/dealhunter/app/core/network/service/FreeToGameApiService.kt`  
**Autenticação:** Nenhuma

| Método | Endpoint | Parâmetros relevantes | Uso no app |
|---|---|---|---|
| `GET` | `games` | `platform="pc"`, `sort-by="release-date"` | Lista de jogos free-to-play para PC |

---

## GamerPower

**Arquivo de serviço:** `core/network/src/main/java/com/dealhunter/app/core/network/service/GamerPowerApiService.kt`  
**Autenticação:** Nenhuma

| Método | Endpoint | Parâmetros relevantes | Uso no app |
|---|---|---|---|
| `GET` | `giveaways` | `platform="pc"`, `type="game"`, `sort-by="date"` | Giveaways ativos de jogos PC |

---

## GG.deals

**Arquivo de serviço:** `core/network/src/main/java/com/dealhunter/app/core/network/service/GgDealsApiService.kt`  
**Autenticação:** API Key via header HTTP adicionado pelo `GgDealsApiKeyInterceptor`  
**Chave de acesso:** `gg_deals_key` (opcional) — cadastrar em [gg.deals](https://gg.deals/)

| Método | Endpoint | Parâmetros relevantes | Uso no app |
|---|---|---|---|
| `GET` | `v1/prices/by-steam-app-id/` | `ids` (CSV de Steam App IDs), `region="br"` | Preços de keyshops para N jogos/DLCs simultaneamente |

> **Restrições importantes:**
> - Aceita apenas **Steam App IDs** (inteiros), **não** Sub IDs (pacotes/edições Steam identificados por `sub/X` no ITAD).
> - Com `region=br`, a GG.deals retorna `currency=BRL` para jogos com listagem keyshop brasileira. Quando não há listagem BR, retorna `currency=USD` — esses casos são ignorados pelo `GgDealsMapper` para evitar exibição de preço em moeda errada.
> - A ausência de chave `gg_deals_key` desativa toda a integração keyshop silenciosamente.
