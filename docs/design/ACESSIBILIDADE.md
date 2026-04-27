# Acessibilidade — GameHunter

> Estado atual e plano de melhoria de acessibilidade. O app **não passou em auditoria formal** ainda.

**Versão coberta:** `v1.8.0`
**Última atualização:** 27/04/2026

---

## Sumário

- [Estado Atual](#estado-atual)
- [Padrões Esperados (Roadmap)](#padrões-esperados-roadmap)
- [Como Auditar](#como-auditar)
- [Checklist de PR](#checklist-de-pr)
- [Recursos Externos](#recursos-externos)

---

## Estado Atual

### O que já existe

- ✅ Tema dark com contraste alto (Primary `#00E5C8` sobre Background `#080B14` ≈ 12:1)
- ✅ Tamanhos de fonte usando `sp` (respeita ajuste do sistema)
- ✅ Touch targets em FABs ≥ 56dp (Material default)
- ✅ Algumas `contentDescription` nos ícones do `core/ui/`:
  - `Icon(..., contentDescription = "Voltar")`
  - `Icon(..., contentDescription = "Filtros")`
  - `Icon(..., contentDescription = "Configurações")`

### O que falta (gaps conhecidos)

| Gap | Impacto | Onde aparece |
|---|---|---|
| Maioria dos `Icon` Composables tem `contentDescription = null` | Ícones puramente decorativos OK; ícones acionáveis quebram TalkBack | Em todas as telas — auditar caso a caso |
| `GameCard` sem `contentDescription` agregada | TalkBack lê fragmentos: "imagem", "Hades", "R$ 49,99" — sem contexto | `core/ui/components/GameCard.kt` |
| Badges (ATL/HOT/FREE) sem label acessível | Cor é o único sinal — invisível para daltônicos e usuários TalkBack | `DealBadge`, `PriceTag` |
| Sem `Modifier.semantics { heading() }` em títulos de seção | TalkBack não consegue navegar por headings | Home, Settings |
| Sem `Modifier.clearAndSetSemantics` em containers | TalkBack lê elementos filhos isoladamente | Cards complexos |
| Falta `stateDescription` em toggles | Switch lê "Ativado/Desativado" sem contexto | Settings |
| Imagens via `AsyncImage` sem fallback semântico se URL falhar | "Imagem" genérico em vez de descrição contextual | GameCard, GameDetail |
| Sem teste de TalkBack documentado | Ninguém testou o app com o leitor de tela | — |

---

## Padrões Esperados (Roadmap)

### 1. Toda imagem com semântica

```kotlin
AsyncImage(
    model = game.coverUrl,
    contentDescription = stringResource(R.string.game_cover_desc, game.title),
    // ...
)
```

### 2. Cards como blocos coesos

```kotlin
Card(
    modifier = Modifier
        .clickable { onClick(game) }
        .semantics(mergeDescendants = true) {
            contentDescription = "${game.title}, ${game.price}, desconto de ${game.discount}%"
        }
) { /* ... */ }
```

### 3. Badges com label acessível

```kotlin
Badge(
    modifier = Modifier.semantics { contentDescription = "All-time low" }
) { Text("ATL") }
```

### 4. Headings de seção

```kotlin
Text(
    text = "Populares em promoção",
    style = MaterialTheme.typography.titleLarge,
    modifier = Modifier.semantics { heading() }
)
```

### 5. Switches com `stateDescription`

```kotlin
Switch(
    checked = enabled,
    onCheckedChange = onToggle,
    modifier = Modifier.semantics {
        stateDescription = if (enabled) "Notificações ativadas" else "Notificações desativadas"
    }
)
```

### 6. Touch targets mínimos

- Botões: ≥ 48dp (Material 3 default)
- Ícones acionáveis: usar `IconButton` (já é 48dp), nunca `Icon` solto com `clickable`

### 7. Contraste WCAG AA mínimo

- Texto normal: ≥ 4.5:1
- Texto grande (≥ 18sp ou 14sp bold): ≥ 3:1
- Componentes UI e ícones: ≥ 3:1

### 8. Independência de cor

- Estados nunca devem depender só da cor (badge HOT vermelha precisa de label "novo mínimo")
- Use ícone + cor + texto

---

## Como Auditar

### Manual com TalkBack

1. **Settings > Acessibilidade > TalkBack** — ativar
2. Abrir o app e navegar swipe por swipe
3. Anotar cada elemento que:
   - Não tem descrição
   - Tem descrição confusa (ex: "image", "icon")
   - Não pode ser ativado por gesto duplo

### Automatizado — Accessibility Scanner

1. Instalar [Google Accessibility Scanner](https://play.google.com/store/apps/details?id=com.google.android.apps.accessibility.auditor)
2. Ativar serviço em Settings > Acessibilidade
3. Em cada tela do app, tocar no botão flutuante azul
4. Revisar relatório (touch targets, contraste, descrições)

### Automatizado — Espresso Accessibility Checks

```kotlin
// Em testes instrumented
import androidx.test.espresso.accessibility.AccessibilityChecks

@Before
fun enableAccessibilityChecks() {
    AccessibilityChecks.enable().setRunChecksFromRootView(true)
}
```

### Automatizado — Compose UI Test

```kotlin
composeRule.onRoot().printToLog("A11y")
composeRule.onAllNodes(hasContentDescription()).assertCountEquals(expectedNumber)
```

---

## Checklist de PR

Cole no template de PR e marque antes de pedir review:

- [ ] Todos os `Icon` Composables têm `contentDescription` ou são marcados explicitamente como decorativos
- [ ] Cards complexos usam `Modifier.semantics(mergeDescendants = true)` com descrição agregada
- [ ] Badges/tags com significado têm `contentDescription`
- [ ] Switches/checkboxes têm `stateDescription`
- [ ] Headings de seção têm `Modifier.semantics { heading() }`
- [ ] Touch targets ≥ 48dp
- [ ] Cores não são o único veículo de informação
- [ ] Testado manualmente com TalkBack na tela alterada

---

## Recursos Externos

- [Material 3 — Accessibility](https://m3.material.io/foundations/accessible-design/overview)
- [Compose Accessibility docs](https://developer.android.com/develop/ui/compose/accessibility)
- [WCAG 2.1 quick ref](https://www.w3.org/WAI/WCAG21/quickref/)
- [Google Accessibility Scanner](https://support.google.com/accessibility/android/answer/6376570)
- [Talkback gestures cheat sheet](https://support.google.com/accessibility/android/answer/6151827)

---

## Veja também

- [DESIGN_SYSTEM.md](./DESIGN_SYSTEM.md) — Cores, contraste, componentes
- [INTERNACIONALIZACAO.md](./INTERNACIONALIZACAO.md) — Strings reutilizáveis
- [../ROADMAP.md](../ROADMAP.md) — Trilha D (qualidade)
