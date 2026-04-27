# GameHunter 🎮

Aplicativo Android para rastreamento de preços de jogos, ofertas históricas, jogos gratuitos e assinaturas. Construído com Jetpack Compose e arquitetura multi-módulo Clean Architecture.

---

## Telas

| Home | Deals | Gratuitos |
|------|-------|-----------|
| HeroCarousel com top deals, seção ATL e jogos grátis | Lista paginada com filtros por loja, desconto e preço | Epic Games semanal, giveaways e catálogo F2P |

| Game Detail | Settings |
|-------------|----------|
| Carousel de screenshots, avaliações Steam/OpenCritic, bundles ativos, assinaturas, histórico de preços com gráfico | Gerenciamento de chaves de API com validação ao vivo |

---

## Funcionalidades

- **Ofertas em tempo real** — preços de múltiplas lojas via IsThereAnyDeal
- **Mínimo histórico** — preço mais baixo de todos os tempos e por loja
- **Histórico de preços** — gráfico com linhas por loja e linha tracejada do ATL
- **Assinaturas** — indica se o jogo está no Game Pass, EA Play, Prime Gaming, etc.
- **Bundles ativos** — lista bundles que contêm o jogo com data de expiração
- **Jogos grátis** — Epic Games Store (semanal), GamerPower giveaways e Free-to-Play
- **Avaliações** — Steam (barra de progresso colorida) + OpenCritic (tier badge)
- **Lista** — salva jogos localmente com snapshot de preços, ordenação configurável e alertas de preço (global ou por jogo) com notificação push, e-mail (SMTP) ou WhatsApp
- **Busca** — pesquisa paginada no catálogo ITAD com histórico persistido
- **Vouchers** — exibe cupons disponíveis em cada loja
- **Pull-to-refresh** em todas as telas principais

> **Telas em construção:** Wishlist, Collection e Stores existem como entradas de menu, porém estão como placeholders nesta versão (`v1.8.0`). Veja o roadmap em [`docs/ROADMAP.md`](./docs/ROADMAP.md).

---

## Stack Técnica

| Camada | Tecnologia |
|--------|------------|
| UI | Jetpack Compose, Material3, Coil 3 |
| Navegação | Navigation Compose 2.8 |
| DI | Hilt 2.52 |
| Rede | Retrofit 2.11, OkHttp, Kotlinx Serialization |
| Banco de dados | Room 2.6 (7 entidades) |
| Paginação | Paging 3 |
| Async | Coroutines + Flow |
| Persistência | DataStore Preferences |
| Linguagem | Kotlin 2.0.21 |
| Build | AGP 8.13.2, KSP 2.0.21 |
| minSdk | 26 (Android 8.0) |

---

## APIs Utilizadas

| API | Uso | Auth |
|-----|-----|------|
| [IsThereAnyDeal](https://docs.isthereanydeal.com/) | Preços, histórico, deals, bundles, assinaturas | API Key (obrigatória) |
| [GG.Deals](https://gg.deals/api/) | Preços em Keyshops | API Key (opcional) |
| [Epic Games Store](https://store-site-backend-static.ak.epicgames.com/) | Jogos grátis da semana | Não requer |
| [FreeToGame](https://www.freetogame.com/api-doc) | Catálogo Free-to-Play | Não requer |
| [GamerPower](https://www.gamerpower.com/api-docs) | Giveaways ativos | Não requer |
| [OpenCritic](https://opencritic.com/) | Score de críticos | Não requer |
| [RAWG](https://rawg.io/apidocs) | Screenshots, metadados | API Key (opcional) |
| [IGDB](https://api-docs.igdb.com/) | Trailers, artes | Client ID + Secret (opcional) |
| [Steam](https://steamcommunity.com/dev) | Conquistas, biblioteca | API Key (opcional) |

---

## Estrutura de Módulos

```
GameHunter/
├── app/                        # Entry point, NavGraph, BottomNav
│
├── core/
│   ├── domain/                 # Modelos, interfaces de repositório, UseCases
│   ├── data/                   # Room, DataStore, implementações dos repositórios
│   ├── network/                # Retrofit, DTOs, interceptors, mappers
│   ├── ui/                     # Design system (tema, cores, tipografia, componentes)
│   └── notifications/          # FCM, alertas de preço
│
└── feature/
    ├── home/                   # Tela inicial com seções de deals
    ├── deals/                  # Lista paginada com filtros
    ├── search/                 # Busca de jogos
    ├── game-detail/            # Detalhes do jogo (preços, gráficos, reviews)
    ├── free-games/             # Jogos grátis (Epic, GamerPower, F2P)
    ├── my-list/                # Jogos salvos localmente (com alertas de preço)
    ├── wishlist/               # Wishlist [PLACEHOLDER — ver ROADMAP]
    ├── collection/             # Coleção pessoal [PLACEHOLDER — ver ROADMAP]
    ├── stores/                 # Lista de lojas suportadas [PLACEHOLDER — ver ROADMAP]
    ├── settings/               # Configurações e chaves de API
    └── media-viewer/           # Visualizador fullscreen de imagens/vídeos
```

---

## Configuração

### 1. Clone o repositório

```bash
git clone https://github.com/Deivison-Costaa/gamehunter.git
cd gamehunter
```

### 2. Obtenha uma chave de API do ITAD

Crie uma conta em [isthereanydeal.com](https://isthereanydeal.com) e gere uma API key em **Account → API**.

### 3. Abra no Android Studio

Abra o projeto no Android Studio Hedgehog (2023.1.1) ou superior.

> Não é necessário adicionar chaves ao código. Todas as chaves são inseridas diretamente no app pela tela **Settings** (ícone de engrenagem no Home).

### 4. Execute

```bash
./gradlew assembleDebug
```

Ou use **Run** no Android Studio com um emulador/dispositivo (API 26+).

---

## APIs Opcionais

Para screenshots via RAWG, insira a chave em **Settings → RAWG API Key**.
Para trailers via IGDB, configure Client ID + Secret em **Settings → IGDB**.

Sem essas chaves o app funciona normalmente — screenshots e trailers simplesmente não aparecem.

---

## Design

- **Fundo**: `#080B14` (azul escuro quase preto)
- **Primária**: `#00E5C8` (ciano)
- **Secundária**: `#7B61FF` (violeta)
- **Fontes**: Space Grotesk (títulos) · Inter (corpo) · JetBrains Mono (preços)
- Dark mode por padrão

---

## Documentação

A pasta [`docs/`](./docs/README.md) reúne toda a documentação técnica e de produto:

- [Arquitetura](./docs/arquitetura/ARQUITETURA.md) e [Diagramas](./docs/arquitetura/DIAGRAMAS.md)
- [Catálogo de Features](./docs/FEATURES.md) e [Telas e Fluxos](./docs/TELAS_E_FLUXOS.md)
- [Contrato das APIs](./docs/api/CONTRATO_API.md), [Autenticação](./docs/api/AUTENTICACAO.md) e [Integrações](./docs/api/INTEGRACOES.md)
- [Banco de Dados](./docs/backend/BANCO_DE_DADOS.md) e [Endpoints externos](./docs/backend/ENDPOINTS.md)
- [Build & Deploy](./docs/operacao/DEPLOY.md), [Build Variants](./docs/operacao/BUILD_VARIANTS.md) e [Testes](./docs/operacao/TESTES.md)
- [Design System](./docs/design/DESIGN_SYSTEM.md), [Acessibilidade](./docs/design/ACESSIBILIDADE.md), [Internacionalização](./docs/design/INTERNACIONALIZACAO.md)
- [Segurança](./docs/seguranca/SEGURANCA.md) e [Privacidade](./docs/seguranca/PRIVACIDADE.md)
- [Como Contribuir](./docs/CONTRIBUTING.md), [Changelog](./docs/CHANGELOG.md) e [Roadmap](./docs/ROADMAP.md)

---

## Licença

MIT © Deivison Costa
