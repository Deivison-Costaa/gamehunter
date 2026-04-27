# Design System — GameHunter

> Documentação visual e de componentes do app. Use ao criar novas telas para manter consistência.

**Versão coberta:** `v1.8.0`
**Última atualização:** 27/04/2026
**Localização do código:** `core/ui/src/main/java/com/dealhunter/app/core/ui/`

---

## Sumário

- [Princípios](#princípios)
- [Cores](#cores)
- [Tipografia](#tipografia)
- [Formas e Elevação](#formas-e-elevação)
- [Componentes Reutilizáveis](#componentes-reutilizáveis)
- [Badges e Tags](#badges-e-tags)
- [Estados de UI](#estados-de-ui)
- [Animações](#animações)
- [Imagens](#imagens)

---

## Princípios

1. **Dark-first** — paleta escura (#080B14) como única opção atual; light é roadmap.
2. **Material 3** — cores semânticas (primary/secondary/tertiary), não nomes ad-hoc.
3. **Tipografia escalonada** — três famílias com papéis claros (display, body, mono).
4. **Estados explícitos** — todo carregamento/erro/vazio usa um Composable dedicado, sem improvisar.
5. **Componente antes de inline** — se um padrão visual aparece em 3+ telas, vira `Composable` em `core:ui`.

---

## Cores

**Arquivo:** `core/ui/src/main/java/com/dealhunter/app/core/ui/theme/Color.kt`

### Paleta principal

| Token | Hex | Uso |
|---|---|---|
| `Background` | `#080B14` | Fundo das telas |
| `Surface` | `#0F1320` | Cards, sheets |
| `SurfaceVariant` | `#161C2E` | Cards secundários |
| `Primary` | `#00E5C8` | CTA principal, links, ícones de destaque |
| `Secondary` | `#7B61FF` | Acentos secundários, badges OFFLINE |
| `Tertiary` | `#FF6B35` | Acentos terciários, alertas |
| `Error` | `#FF4D6D` | Estados de erro, badges HOT |
| `Success` | `#00C896` | Confirmações, badges FREE |

### Cores semânticas (Material 3)

```kotlin
// core/ui/theme/Theme.kt
private val DarkColorScheme = darkColorScheme(
    primary = Primary,
    onPrimary = OnPrimary,
    secondary = Secondary,
    onSecondary = OnSecondary,
    tertiary = Tertiary,
    background = Background,
    onBackground = OnBackground,
    surface = Surface,
    surfaceVariant = SurfaceVariant,
    error = Error,
    // ...
)
```

> **Glass surface (Android 12+):** componentes específicos usam `RenderEffect.createBlurEffect()` sobre `#CC0F1320` para efeito glassmorphism.

### Contraste

A paleta foi pensada para WCAG AA em dark mode. Combinações principais:

| Foreground / Background | Ratio | WCAG |
|---|---|---|
| Primary `#00E5C8` em Background `#080B14` | ~12:1 | AAA |
| OnSurface (`#FFFFFF` 87%) em Surface `#0F1320` | ~14:1 | AAA |
| Tertiary `#FF6B35` em Background | ~5.8:1 | AA |

> Auditoria de contraste é parte do roadmap — ver [ACESSIBILIDADE.md](./ACESSIBILIDADE.md).

---

## Tipografia

**Arquivo:** `core/ui/src/main/java/com/dealhunter/app/core/ui/theme/Typography.kt`

### Famílias

| Família | Uso | Importação |
|---|---|---|
| **Space Grotesk** | Títulos (display, headline) | Google Fonts |
| **Inter** | Corpo, labels, botões | Google Fonts |
| **JetBrains Mono** | Preços (`PriceTextStyle`) | Google Fonts |

### Escala Material 3

| Estilo | Família | Tamanho | Uso |
|---|---|---|---|
| `displayLarge` | Space Grotesk | 57sp | Hero (raro) |
| `displayMedium` | Space Grotesk | 45sp | Páginas vazias |
| `headlineLarge` | Space Grotesk | 32sp | Título de tela |
| `headlineMedium` | Space Grotesk | 28sp | Título de seção |
| `headlineSmall` | Space Grotesk | 24sp | Subtítulo |
| `titleLarge` | Inter | 22sp | Card title (grande) |
| `titleMedium` | Inter | 16sp | Card title (médio) |
| `titleSmall` | Inter | 14sp | Tab labels |
| `bodyLarge` | Inter | 16sp | Texto principal |
| `bodyMedium` | Inter | 14sp | Texto secundário |
| `bodySmall` | Inter | 12sp | Captions, timestamps |
| `labelLarge` | Inter | 14sp | Botões |
| `PriceTextStyle` (custom) | JetBrains Mono Bold | 15sp | Preços em cards e detalhes |

### Convenção de uso

```kotlin
Text(
    text = game.title,
    style = MaterialTheme.typography.titleLarge,
    color = MaterialTheme.colorScheme.onSurface,
)
```

---

## Formas e Elevação

**Arquivo:** `core/ui/src/main/java/com/dealhunter/app/core/ui/theme/Shape.kt`

| Shape | Raio | Uso |
|---|---|---|
| `Shapes.extraSmall` | 4dp | Badges, chips |
| `Shapes.small` | 8dp | TextField, button |
| `Shapes.medium` | 12dp | Card padrão |
| `Shapes.large` | 16dp | Card grande, dialog |
| `Shapes.extraLarge` | 24dp | Bottom sheet |

**Elevação:** Material 3 usa "tonal elevation" (cor levemente mais clara) em vez de shadow drop. Default em cards é `2dp` (Surface) → `4dp` (SurfaceVariant).

---

## Componentes Reutilizáveis

**Localização:** `core/ui/src/main/java/com/dealhunter/app/core/ui/components/`

| Componente | Descrição | Onde é usado |
|---|---|---|
| `GameCard` | Card com imagem, título, preço, badges | Home, Search, Deals, MyList, FreeGames |
| `PriceTag` | Tag de preço/desconto canto do card | GameCard, GameDetail |
| `DealBadge` | Badge inline (ATL/HOT/FREE) | GameCard, GameDetail |
| `OfflineBadge` | Badge "salvo localmente" | GameCard (em listagens), MyList |
| `ApiKeyLockedState` | Tela "configure API para continuar" | Home, Deals (sem chave ITAD) |
| `EmptyState` | Tela vazia com ícone + título + descrição | MyList, Search, FreeGames |
| `ErrorState` | Tela de erro com botão "Tentar novamente" | Todas as telas com loading |
| `ShimmerSkeleton` | Placeholder animado de carregamento | Todas as listagens |
| `ViewToggleFab` | FAB para alternar grid/list | Deals, MyList |
| `ViewMode` | Enum `GRID`/`LIST` (não-Composable) | Persistido em DataStore |

### Anatomia do `GameCard`

```
┌─────────────────────────┐
│  [PriceTag (canto)]     │
│                         │
│   IMAGEM (Coil)         │
│                         │
│  [DealBadge] [Offline]  │
├─────────────────────────┤
│  Título do Jogo         │
│  Developer              │
│  R$ 79,99 (-50%)        │
└─────────────────────────┘
```

---

## Badges e Tags

| Badge | Cor | Quando aparece |
|---|---|---|
| **ATL** (All-Time Low) | `#FFB300` (ouro) | Preço == menor histórico |
| **FREE** | `#00C896` (verde) | Preço = 0 |
| **HOT** | `#FF4D6D` (rosa) | Flag ITAD `"N"` (novo mínimo histórico) |
| **OFFLINE** | `#7B61FF` (roxo) | Jogo está em `saved_games` (snapshot offline) |

Convenção: badges usam `Shapes.extraSmall` + tipografia `labelSmall` + padding 4dp horizontal × 2dp vertical.

---

## Estados de UI

Todo `XxxScreen.kt` deve cobrir 4 estados via `UiState<T>`:

| Estado | Composable | Comportamento |
|---|---|---|
| `Loading` | `CircularProgressIndicator` (24dp, stroke 2dp) ou `ShimmerSkeleton` | Centralizado ou em substituição aos cards |
| `Success` | Conteúdo real | Pull-to-refresh dispara nova carga |
| `Error` | `ErrorState` | Botão "Tentar novamente" obrigatório |
| `Locked` (apenas Home/Deals) | `ApiKeyLockedState` | Ícone de cadeado + CTA "Configurar" |
| `Empty` | `EmptyState` | Para listagens vazias (busca sem resultado, MyList vazia) |

---

## Animações

**Arquivo:** `core/ui/src/main/java/com/dealhunter/app/core/ui/animation/StaggeredAnimation.kt`

- **`StaggeredAnimation`** — animação escalonada de entrada para listas (cada item aparece com 50ms de delay sobre o anterior)
- **Coil crossfade** — 300ms automático em `AsyncImage`
- **Lottie** — usado em telas de "loading rico" (Lottie Compose 6.6.2 está em deps)
- **Compose default** — `animateContentSize()`, `AnimatedVisibility`, transições padrão Material 3

---

## Imagens

- **Lib:** Coil 3 (`coil3.compose.AsyncImage`, `SubcomposeAsyncImage`)
- **Cache:** OkHttp (memória + disco) configurado por padrão
- **Fallback:** ícone broken-image quando falha
- **Convenção:** sempre passar `contentDescription` mesmo que decorativo (`null` apenas se for puramente decorativo dentro de outro componente acessível)

```kotlin
AsyncImage(
    model = game.coverUrl,
    contentDescription = "Capa de ${game.title}",
    modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f),
    contentScale = ContentScale.Crop,
)
```

---

## Veja também

- [ACESSIBILIDADE.md](./ACESSIBILIDADE.md) — Padrões de TalkBack, contentDescription, contraste
- [INTERNACIONALIZACAO.md](./INTERNACIONALIZACAO.md) — Estratégia de strings
- [../FEATURES.md](../FEATURES.md) — Features que usam cada componente
