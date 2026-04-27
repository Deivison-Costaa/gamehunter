# Integrações Externas — Visão Operacional

> Tabela de bolso para tudo que envolve as 9 APIs consumidas pelo app: onde criar conta, limites conhecidos, comportamento se a chave estiver ausente, e cuidados específicos.

**Última atualização:** 27/04/2026

> Para o contrato de cada endpoint use [`CONTRATO_API.md`](./CONTRATO_API.md). Para o fluxo de armazenamento de chaves use [`AUTENTICACAO.md`](./AUTENTICACAO.md). Este documento é a "operacional".

---

## Sumário

- [Tabela Resumo](#tabela-resumo)
- [Detalhes por Integração](#detalhes-por-integração)
- [Plano de Fallback](#plano-de-fallback)
- [Como Testar Manualmente](#como-testar-manualmente)
- [APIs Adicionais Recomendadas](#apis-adicionais-recomendadas)

---

## Tabela Resumo

| API | Obrigatória | Onde criar a chave | Plano gratuito | Rate limit conhecido | Fallback se faltar |
|---|---|---|---|---|---|
| **IsThereAnyDeal (ITAD)** | ✅ Sim | https://isthereanydeal.com/dev/ | Sim, ilimitado para uso pessoal | ~15 req/s; 429 com retry após | App não funciona — banner "Configure" |
| **GG.deals** | ❌ Opcional | https://gg.deals/ (contato com a equipe) | Sim, com aprovação | Não documentado publicamente | Sem preços de keyshop |
| **RAWG** | ❌ Opcional | https://rawg.io/apidocs | 20.000 req/mês grátis | 429 → backoff manual | Sem screenshots; só capa do ITAD |
| **IGDB / Twitch** | ❌ Opcional | https://dev.twitch.tv/console/apps | 4 req/s; ilimitado mensal | 429 → 1s delay | Sem trailers em vídeo |
| **Steam Web API** | ❌ Opcional | https://steamcommunity.com/dev/apikey | 100.000 req/dia | 429 → backoff | Sem achievements/news |
| **Steam Store** | ❌ Não requer | — | Sem chave | Throttling agressivo (5xx) | Banner Steam não aparece |
| **OpenCritic** | ❌ Não requer | — | Sem chave (público) | Não documentado | Sem score crítico |
| **Epic Games** | ❌ Não requer | — | Sem chave (CDN público) | Sem rate limit conhecido | Seção Epic vazia |
| **FreeToGame** | ❌ Não requer | — | Sem chave | Sem rate limit | Seção F2P vazia |
| **GamerPower** | ❌ Não requer | — | Sem chave | Sem rate limit | Seção giveaways vazia |
| **HowLongToBeat** | ❌ Opt-in | — | Sem chave (não-oficial) | Não documentado; protocolo pode mudar sem aviso | Card "Tempo de jogo" não aparece |

---

## Detalhes por Integração

### IsThereAnyDeal (ITAD) — Núcleo do app

- **Onde criar a chave:** acesse [isthereanydeal.com/dev/](https://isthereanydeal.com/dev/), faça login, crie um app e copie a `API Key`.
- **Esforço de cadastro:** 2 minutos.
- **Documentação oficial:** https://docs.isthereanydeal.com/
- **Cuidado #1 — Country code obrigatório:** quase todos os endpoints precisam de `country=BR` para retornar preços em BRL. Sem isso volta USD.
- **Cuidado #2 — `games/overview/v2` retorna wrapper:** o JSON é `{"prices": [...]}`, **não** uma lista direta. Se desserializar errado, falha silenciosa.
- **Cuidado #3 — Steam shop ID = 61:** `lookup/id/shop/61/v1` é a única forma batch de converter `app/X` ou `sub/X` em UUIDs ITAD.

### GG.deals — Preços de keyshop

- **Onde criar a chave:** procedimento manual via contato com a equipe da GG.deals.
- **Cuidado #1 — Apenas Steam App IDs:** **não aceita Sub IDs** (pacotes Steam). Para edições/pacotes esta integração não funciona.
- **Cuidado #2 — Currency mismatch:** com `region=br`, a API retorna `currency=USD` para jogos sem listagem keyshop brasileira. O `GgDealsMapper` filtra essas entradas — é por design.
- **Cuidado #3 — Toggle do usuário:** o usuário pode desligar globalmente em Settings (`keyshop_enabled=false`) ou por jogo (`ignored_keyshop_game_ids`).

### RAWG — Screenshots e metadados

- **Onde criar a chave:** [rawg.io/apidocs](https://rawg.io/apidocs).
- **Esforço de cadastro:** 1 minuto.
- **Cuidado:** o app só consulta RAWG **sob demanda** (lazy), quando a tela de detalhe é aberta. Não polui o quota mensal com pré-fetch.

### IGDB / Twitch — Trailers

- **Como obter:**
  1. Criar app em [dev.twitch.tv/console/apps](https://dev.twitch.tv/console/apps) → copiar `Client ID`.
  2. Gerar token via OAuth Client Credentials:
     ```bash
     curl -X POST "https://id.twitch.tv/oauth2/token" \
       -d "client_id=SEU_CLIENT_ID" \
       -d "client_secret=SEU_CLIENT_SECRET" \
       -d "grant_type=client_credentials"
     ```
  3. Colar o `access_token` no app.
- **Cuidado:** o token expira (~60 dias). O `IgdbAuthInterceptor` registra warning quando recebe 401, mas **não renova automaticamente**. O usuário precisa regerar manualmente.

### Steam Web API — Achievements / News

- **Onde criar a chave:** [steamcommunity.com/dev/apikey](https://steamcommunity.com/dev/apikey) (precisa de uma conta Steam ativa).
- **Cuidado:** chave pessoal — não compartilhar no GitHub. O app armazena criptografada, mas se o usuário fizer screenshot da tela de Settings o conteúdo ficaria visível.

### Steam Store — Banner e DLCs (sem chave)

- **Sem cadastro.**
- **Cuidado #1 — Scraping HTML do banner:** se a Steam mudar o CSS da frontpage, a regex `clusters/frontpage/page_bg_mobile` pode parar de capturar. Tem `runCatching` em volta para falhar silenciosamente.
- **Cuidado #2 — Sem batch:** `appdetails` aceita apenas UM `appid` por chamada. Para N DLCs: `Semaphore(5)` + `delay(100ms)`.

### HowLongToBeat — Tempo de jogo (opt-in beta, v1.9.0+)

- **Endpoint:** não-oficial. Descoberto via inspeção dos chunks Next.js do site.
- **Protocolo (2 chamadas):**
    1. `GET https://howlongtobeat.com/api/find/init?t={Date.now()}` → retorna `{token, hpKey, hpVal}`. O `hpKey` é um nome dinâmico (formato `ign_xxxxxxxx`) que rotaciona; o servidor amarra o token a IP+User-Agent.
    2. `POST https://howlongtobeat.com/api/find` com headers `x-auth-token`, `x-hp-key`, `x-hp-val`, e body JSON com `searchType`, `searchTerms`, opções de filtro padrão **e mais o par `[hpKey]: hpVal`** (sim, hpKey/hpVal aparece tanto em headers quanto no corpo — sem isso o servidor responde 400).
- **Headers obrigatórios** (ambas as chamadas): `User-Agent` browser-like + `Referer: https://howlongtobeat.com/`. Sem eles → 403.
- **Resposta da search:** `{count, data: [{game_id, game_name, comp_main, comp_plus, comp_100, ...}]}`. Tempos em **segundos** — converter dividindo por 3600.
- **Cuidado #1 — feature opt-in:** default OFF em Settings (`hltb_enabled=false`). O `GameDetailViewModel` só chama o repository se a flag estiver ligada.
- **Cuidado #2 — fallback gracioso obrigatório:** qualquer falha (timeout, 4xx/5xx, parse error, similaridade < 0.8, `comp_main=0`) → repository retorna `null`, badge não renderiza. Nunca expor erro ao usuário.
- **Cuidado #3 — match defensivo:** Levenshtein normalizado entre query e `game_name` retornado, threshold 0.8. Honra ordem de popularidade da HLTB mas troca pra resultado posterior se claramente mais próximo (lookup "Hades II" não pode pegar "Hades").
- **Cuidado #4 — token expira (403 mid-session):** repository repete `init + retry` 1x automaticamente — comportamento idêntico ao próprio JS do site.
- **Cache local:** Room (tabela `hltb_cache`, TTL 30 dias). Em falhas de rede, dados stale ainda são surfaced em vez de esconder o card.

### OpenCritic, Epic, FreeToGame, GamerPower

- Públicas, sem cadastro. Usam o cliente OkHttp `default` (apenas `LoggingInterceptor`).
- **Cuidado Epic:** o endpoint `freeGamesPromotions` retorna jogos passados, atuais e futuros — o app filtra com `isCurrentlyFree()`.

---

## Plano de Fallback

Cenários de falha e o que o usuário vê:

| Cenário | Sintoma | Tratamento atual |
|---|---|---|
| ITAD fora do ar | Home, Deals, Detalhes em estado de erro | `ErrorState` com botão "Tentar novamente" |
| ITAD HTTP 429 | Lentidão em vez de erro | `RateLimitInterceptor`: 1s → 2s → 4s, max 3 retries |
| RAWG fora | Sem screenshots | Tela de detalhe não exibe a seção (silencioso) |
| IGDB token expirado | Sem trailers | Log de warning; nada visível ao usuário |
| GG.deals fora | Preços oficiais aparecem normais | Sem badge keyshop (silencioso) |
| Sem internet | Tela em erro; My List acessível com snapshot | Cache Room serve metadados; preços ficam stale |
| Steam Store rate limit | Banner some; DLCs com falhas | `runCatching { }.getOrDefault(...)` em todas as bordas |

---

## Como Testar Manualmente

Comandos `curl` para validar cada API antes de configurar no app:

### ITAD
```bash
curl "https://api.isthereanydeal.com/games/search/v1?title=Hades&results=3&key=SUA_CHAVE"
```

### RAWG
```bash
curl "https://api.rawg.io/api/games?search=Hades&key=SUA_CHAVE"
```

### IGDB
```bash
curl -X POST "https://api.igdb.com/v4/games" \
  -H "Client-ID: SEU_CLIENT_ID" \
  -H "Authorization: Bearer SEU_TOKEN" \
  -d "fields name; where name = \"Hades\";"
```

### Steam Store (sem chave)
```bash
curl "https://store.steampowered.com/api/appdetails?appids=1145360&cc=br&l=brazilian"
```

### GG.deals
```bash
curl "https://gg.deals/api/v1/prices/by-steam-app-id/?ids=1145360&region=br" \
  -H "X-Api-Key: SUA_CHAVE"
```

### Epic Free Games
```bash
curl "https://store-site-backend-static.ak.epicgames.com/freeGamesPromotions?locale=pt-BR&country=BR&allowCountries=BR"
```

---

## APIs Adicionais Recomendadas

> Candidatas para expandir o app no futuro. Detalhamento completo no [ROADMAP](../ROADMAP.md), seção "Trilha B".

| API | Finalidade | Custo | Esforço |
|---|---|---|---|
| **CheapShark** | Cross-check de preços US, fallback do ITAD | Grátis, sem chave | Baixo |
| **ProtonDB** | Tier de compatibilidade Steam Deck/Linux | Grátis, sem chave | Baixo |
| **HowLongToBeat** | Tempo médio para zerar (Main, Main+Side, 100%) | Scraping não-oficial | Médio |
| **GOG free games** | Adicionar GOG ao feed de "Gratuitos" | Grátis, sem chave | Baixo |
| **Itch.io** | Indies em promoção | Grátis com chave | Baixo |
| **Reddit r/GameDeals** | Feed comunitário curado | Grátis, rate-limited | Baixo |
| **YouTube Data v3** | Trailers oficiais (fallback IGDB) | Grátis (10k req/dia) | Baixo |
| **Twitch Helix** | Streamers ao vivo do jogo | Grátis (já tem OAuth IGDB) | Baixo |
| **Steam Charts** | Jogadores online | Grátis, não-oficial | Baixo |
| **PCGamingWiki** | Compatibilidade, fixes, requisitos | Grátis | Médio |

---

## Veja também

- [CONTRATO_API.md](./CONTRATO_API.md) — Schemas JSON e exemplos de resposta
- [AUTENTICACAO.md](./AUTENTICACAO.md) — Armazenamento criptografado e fluxo de teste de chave
- [../backend/ENDPOINTS.md](../backend/ENDPOINTS.md) — Tabela de todos os endpoints consumidos
- [../ROADMAP.md](../ROADMAP.md) — Roadmap de novas integrações
