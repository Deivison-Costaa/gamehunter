# GameHunter

> App Android para monitoramento de preços de jogos PC. Agrega ofertas de múltiplas lojas (Steam, GOG, Humble, Nuuvem, etc.) via API do IsThereAnyDeal, com alertas de preço, lista pessoal, wishlist e descoberta de jogos gratuitos.

**Desenvolvido por:** GianBala  
**Versão atual:** `v1.8.0`  
**Status:** `Em desenvolvimento`

---

## Sumário

- [Visão Geral](#visão-geral)
- [Stack Tecnológica](#stack-tecnológica)
- [Pré-requisitos](#pré-requisitos)
- [Como Rodar Localmente](#como-rodar-localmente)
- [Estrutura de Módulos](#estrutura-de-módulos)
- [Documentação Relacionada](#documentação-relacionada)

---

## Visão Geral

O GameHunter é um aplicativo Android nativo que permite ao usuário acompanhar preços de jogos PC em múltiplas lojas digitais. O app consome a API do **IsThereAnyDeal (ITAD)** como fonte principal de dados de preços e deals, complementada por **RAWG** e **IGDB** para metadados e mídia, **Steam Store** para DLCs e edições, e **OpenCritic** para avaliações críticas.

**Usuários principais:** Jogadores PC que querem economizar em compras de jogos.

**Principais fluxos:**
- Busca e descoberta de jogos com preços atuais e histórico
- Tela de detalhe: preços por loja, ATL, histórico de preços, DLCs, bundles, assinaturas
- Deals paginados com filtros (lojas, desconto mínimo)
- Lista pessoal com snapshots de preço offline
- Wishlist com alertas automáticos de preço (push, email, WhatsApp)
- Jogos gratuitos e giveaways (Epic, FreeToGame, GamerPower)

**Integrações externas:** ITAD, RAWG, IGDB/Twitch, Steam Store/API, OpenCritic, Epic Games Store, FreeToGame, GamerPower, GG.deals (keyshops — opcional).

---

## Stack Tecnológica

| Camada | Tecnologia | Versão |
|---|---|---|
| Linguagem | Kotlin | 2.0.21 |
| Build | Android Gradle Plugin | 8.13.2 |
| UI | Jetpack Compose + Material3 | BOM 2024.12.01 |
| DI | Hilt (KSP) | 2.52 |
| Rede | Retrofit + OkHttp | 2.11.0 / 4.12.0 |
| Serialização | Kotlinx Serialization | 1.7.3 |
| Banco de dados | Room (SQLite) | 2.6.1 |
| Paginação | Paging 3 | 3.3.4 |
| Async | Coroutines + Flow | 1.9.0 |
| Imagens | Coil | 3.0.4 |
| Gráficos | Vico | 2.0.0-beta.3 |
| Vídeo | Media3 / ExoPlayer | 1.5.1 |
| Background | WorkManager + AlarmManager | 2.10.0 |
| Preferências | DataStore Preferences | 1.1.2 |
| Criptografia | Security Crypto (AES-256) | 1.1.0-alpha06 |
| Animações | Lottie | 6.6.2 |
| SDK mínimo | Android 8.0 (Oreo) | API 26 |
| SDK alvo | Android 15 | API 35 |

---

## Pré-requisitos

- **Android Studio** Hedgehog ou superior
- **JDK 11+** (embutido no Android Studio)
- **Dispositivo ou emulador** com Android 8.0+ (API 26+)
- **Chave de API ITAD** — obrigatória para funcionar. Obter em [isthereanydeal.com/dev/](https://isthereanydeal.com/dev/)
- Chaves opcionais: RAWG API Key, IGDB Client ID + Token, Steam API Key, GG.deals API Key (para preços keyshop)

---

## Como Rodar Localmente

```bash
# 1. Clone o repositório
git clone <url-do-repositorio>
cd gamehunter

# 2. Abra no Android Studio
# File > Open > selecione a pasta gamehunter/

# 3. Sincronize o Gradle
# Clique em "Sync Now" quando solicitado, ou:
./gradlew --refresh-dependencies

# 4. Build debug
./gradlew assembleDebug

# 5. Instale no dispositivo/emulador conectado
./gradlew installDebug
```

> Ao abrir o app pela primeira vez, acesse **Configurações** e insira sua chave de API do ITAD. Sem ela, as telas de preços e deals não funcionam.

---

## Estrutura de Módulos

```
gamehunter/
├── app/                    # Entry point, NavGraph, MainActivity
├── core/
│   ├── domain/             # Modelos e interfaces de repositório (Kotlin puro)
│   ├── data/               # Room, DataStore, implementações de repositório
│   ├── network/            # Retrofit, DTOs, interceptors, NetworkModule
│   ├── ui/                 # Design system, tema, componentes Compose compartilhados
│   └── notifications/      # WorkManager, AlarmManager, alertas de preço
└── feature/
    ├── home/               # Tela inicial com trending deals
    ├── search/             # Busca com histórico
    ├── deals/              # Feed paginado de ofertas
    ├── game-detail/        # Detalhe: preços, ATL, DLCs, bundles, mídia
    ├── my-list/            # Lista pessoal de jogos salvos
    ├── free-games/         # Jogos gratuitos e giveaways
    ├── wishlist/           # Lista de desejos com alertas
    ├── collection/         # Coleção do usuário
    ├── stores/             # Listagem de lojas
    ├── settings/           # Chaves de API e configurações de notificação
    └── media-viewer/       # Visualizador de screenshots e trailers
```

| Módulo | Responsabilidade |
|---|---|
| `:app` | Ponto de entrada, NavHost, BottomNavBar, tema global |
| `:core:domain` | Modelos de domínio, interfaces de repositório — sem deps Android |
| `:core:data` | Room DB, DataStore, implementações de repositório, módulos Hilt |
| `:core:network` | Retrofit services, DTOs, interceptors, NetworkModule |
| `:core:ui` | Tema Material3, cores, tipografia, componentes reutilizáveis |
| `:core:notifications` | PriceAlertWorker, AlarmManager scheduler, BootReceiver |
| `:feature:home` | Trending deals, jogos populares, seções descoberta |
| `:feature:search` | Busca por título com histórico persistido |
| `:feature:deals` | Feed paginado de ofertas com filtros avançados |
| `:feature:game-detail` | Tela completa: preços/loja, ATL, histórico, DLCs, bundles, mídia, assinaturas |
| `:feature:my-list` | Jogos salvos com snapshot de preço offline |
| `:feature:free-games` | Jogos gratuitos Epic + F2P + giveaways |
| `:feature:wishlist` | Lista de desejos com alertas de preço configuráveis |
| `:feature:collection` | Coleção pessoal do usuário |
| `:feature:stores` | Listagem e detalhes das lojas disponíveis |
| `:feature:settings` | Gerenciamento de API keys, notificações, preferências |
| `:feature:media-viewer` | Visualizador fullscreen de screenshots e trailers ExoPlayer |

---

## Documentação Relacionada

| Documento | Descrição |
|---|---|
| [Arquitetura](./arquitetura/ARQUITETURA.md) | Clean Architecture, módulos, fluxo de dados, decisões técnicas |
| [Banco de Dados](./backend/BANCO_DE_DADOS.md) | Esquema Room, entidades, DAOs, migrations |
| [Endpoints das APIs](./backend/ENDPOINTS.md) | Tabela completa de rotas de todas as APIs consumidas |
| [Contrato das APIs](./api/CONTRATO_API.md) | Contratos detalhados com exemplos request/response |
| [Autenticação](./api/AUTENTICACAO.md) | Gestão de API keys, criptografia, interceptors |
| [Deploy e Build](./operacao/DEPLOY.md) | Build, signing, release, troubleshooting |
| [Changelog](./CHANGELOG.md) | Histórico de versões |
