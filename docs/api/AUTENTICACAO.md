# Autenticação e Gerenciamento de API Keys — GameHunter

**Mecanismo principal:** API Keys para serviços externos (não há autenticação de usuário no app)  
**Última atualização:** 11/05/2026

---

## Sumário

- [Visão Geral](#visão-geral)
- [Chaves de API Gerenciadas](#chaves-de-api-gerenciadas)
- [Armazenamento Seguro](#armazenamento-seguro)
- [Fluxo de Configuração](#fluxo-de-configuração)
- [Interceptors de Rede](#interceptors-de-rede)
- [Recuperação de Falhas](#recuperação-de-falhas)

---

## Visão Geral

O GameHunter **não possui autenticação de usuário**. O app não cria contas, não faz login e não envia dados para servidores próprios. A autenticação que existe é com **APIs externas de terceiros**, via API Keys fornecidas pelo próprio usuário na tela de Configurações.

A chave ITAD é obrigatória para o funcionamento das telas de preços e deals. As demais (RAWG, IGDB, Steam) são opcionais e complementam metadados e mídia.

---

## Chaves de API Gerenciadas

| Chave | Serviço | Obrigatória | Como Obter |
|---|---|---|---|
| `itad_key` | IsThereAnyDeal | **Sim** | [isthereanydeal.com/dev/](https://isthereanydeal.com/dev/) |
| `rawg_key` | RAWG | Não | [rawg.io/apidocs](https://rawg.io/apidocs) |
| `igdb_client_id` | IGDB / Twitch | Não | [dev.twitch.tv](https://dev.twitch.tv/console/apps) |
| `igdb_client_secret` | IGDB / Twitch | Não | Mesmo app do Client ID — habilita renovação automática de token |
| `igdb_token` | IGDB / Twitch | Não | OAuth Client Credentials (`id.twitch.tv/oauth2/token`) — renovado automaticamente se `igdb_client_secret` estiver configurado |
| `steam_key` | Steam Web API | Não | [steamcommunity.com/dev/apikey](https://steamcommunity.com/dev/apikey) |
| `gg_deals_key` | GG.deals (keyshops) | Não | [gg.deals](https://gg.deals/) |

---

## Armazenamento Seguro

As chaves são armazenadas em `EncryptedSharedPreferences` (biblioteca `androidx.security:security-crypto`) com os seguintes esquemas de criptografia:

| Camada | Algoritmo |
|---|---|
| MasterKey | AES256_GCM |
| Criptografia de chaves | AES256_SIV |
| Criptografia de valores | AES256_GCM |

**Arquivo de preferências:** `dealhunter_api_keys` (armazenado no diretório privado do app, inacessível sem root).

**Implementação:**
- `ApiKeyDataStore.kt` — `core/data/src/main/java/com/dealhunter/app/core/data/datastore/ApiKeyDataStore.kt`
- `ApiKeyProviderImpl.kt` — `core/data/src/main/java/com/dealhunter/app/core/data/network/ApiKeyProviderImpl.kt`
- Interface `ApiKeyProvider` — `core/network/src/main/java/com/dealhunter/app/core/network/ApiKeyProvider.kt`

As chaves são mantidas em `MutableStateFlow` em memória para reatividade imediata na UI. **Warmup pattern**: `ApiKeyDataStore.warmup()` é chamado em `DealHunterApp.onCreate()` antes de qualquer request de rede; carrega os valores do `EncryptedSharedPreferences` nos StateFlows via `Dispatchers.IO`. Interceptors HTTP usam `getXxxSync()` que retorna o valor em memória — se warmup ainda não completou, fazem fallback lendo `prefs` diretamente na thread do OkHttp dispatcher (thread-safe via `lazy {}` sincronizado do Kotlin).

**Token Twitch auto-renovado**: `IgdbTokenAuthenticator` (OkHttp `Authenticator`) detecta resposta 401 e chama `TwitchOAuthApiService.fetchToken(clientId, clientSecret)` para renovar automaticamente o token expirado (~60 dias). Usa `AtomicBoolean` CAS para que apenas um thread faça o refresh; os demais retornam imediatamente com o token atual. Requer `igdb_client_secret` configurado pelo usuário.

---

## Fluxo de Configuração

```mermaid
sequenceDiagram
    actor U as Usuário
    participant S as SettingsScreen
    participant VM as SettingsViewModel
    participant R as ApiKeyRepository
    participant DS as ApiKeyDataStore
    participant API as ITAD API

    U->>S: Insere chave ITAD no campo
    S->>VM: onItadKeySave(key)
    VM->>R: validateItadKey(key)
    R->>API: GET games/search/v1?title=test (com a nova key)
    alt Chave válida (HTTP 200)
        API-->>R: Lista de jogos
        R->>DS: saveItadKey(key) → EncryptedSharedPreferences
        DS-->>VM: isItadConfigured = true
        VM-->>S: Exibe confirmação "Chave salva"
    else Chave inválida (HTTP 401/403)
        R-->>VM: Erro de validação
        VM-->>S: Exibe erro "Chave inválida"
    end
```

---

## Interceptors de Rede

### `ApiKeyInterceptor`
**Arquivo:** `core/network/src/main/java/com/dealhunter/app/core/network/interceptor/ApiKeyInterceptor.kt`

Adiciona automaticamente `?key=<itad_key>` como query parameter em todas as requisições ITAD. Usa `runBlocking { apiKeyProvider.getItadKey() }` para ler a chave de forma síncrona dentro do interceptor. Se a chave for `null`, a requisição prossegue sem o parâmetro (resultará em 401 da API).

```
Request original:  GET https://api.isthereanydeal.com/games/info/v2?id=abc
Request final:     GET https://api.isthereanydeal.com/games/info/v2?id=abc&key=SUA_CHAVE
```

### `IgdbAuthInterceptor`
**Arquivo:** `core/network/src/main/java/com/dealhunter/app/core/network/interceptor/IgdbAuthInterceptor.kt`

Adiciona headers de autenticação Twitch/IGDB em todas as requisições:
```
Client-ID: <igdb_client_id>
Authorization: Bearer <igdb_token>
```

Mantém cache do token em `AtomicReference` para evitar leituras repetidas. Registra warning no log caso a API retorne 401 (token expirado).

### `GgDealsApiKeyInterceptor`
**Arquivo:** `core/network/src/main/java/com/dealhunter/app/core/network/interceptor/GgDealsApiKeyInterceptor.kt`

Adiciona o header de autenticação da GG.deals em todas as requisições do cliente `"ggDeals"`. A ausência da chave não bloqueia a requisição — a integração é silenciosamente ignorada no repositório quando `gg_deals_key` é nulo ou vazio.

### `RateLimitInterceptor`
**Arquivo:** `core/network/src/main/java/com/dealhunter/app/core/network/interceptor/RateLimitInterceptor.kt`

Intercepta respostas HTTP 429 (Too Many Requests) e realiza retry com backoff exponencial:

| Tentativa | Espera |
|---|---|
| 1ª | 1 segundo |
| 2ª | 2 segundos |
| 3ª | 4 segundos |

Respeita o header `Retry-After` se presente. Máximo de 3 tentativas antes de propagar o erro.

Aplicado nos clientes OkHttp `"itad"` e `"steamStore"`.

---

## Recuperação de Falhas

O `ApiKeyDataStore` implementa estratégia de recuperação em caso de corrupção do arquivo criptografado:

```
1. Tenta inicializar EncryptedSharedPreferences
   ↓ falha (arquivo corrompido, chave master inválida)
2. Deleta o arquivo de preferências corrompido
3. Recria EncryptedSharedPreferences do zero
   ↓ falha novamente (ex: problema no Keystore do dispositivo)
4. Fallback para SharedPreferences comum
   (arquivo: "dealhunter_api_keys_plain")
   ⚠️ As chaves ficam sem criptografia neste estado de emergência
```

O usuário precisará reinserir as chaves após uma recuperação, pois os dados criptografados anteriores são perdidos.
