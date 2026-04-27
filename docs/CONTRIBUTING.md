# Como Contribuir — GameHunter

> Bem-vindo! Este documento explica o fluxo de contribuição, padrões de código e checklist de PR. O projeto é mantido por uma pessoa e está aberto a ajudas de fora.

**Última atualização:** 27/04/2026

---

## Sumário

- [Antes de Começar](#antes-de-começar)
- [Setup do Ambiente](#setup-do-ambiente)
- [Fluxo de Contribuição](#fluxo-de-contribuição)
- [Padrão de Branches](#padrão-de-branches)
- [Padrão de Commits](#padrão-de-commits)
- [Estilo de Código](#estilo-de-código)
- [Checklist de PR](#checklist-de-pr)
- [Onde Pedir Ajuda](#onde-pedir-ajuda)

---

> ⚠️ **Workflow oficial:** Toda task de implementação segue [`docs/WORKFLOW.md`](./WORKFLOW.md) — 10 estágios do ROADMAP até o GitHub Release. Este CONTRIBUTING cobre os padrões de código e PR; o WORKFLOW cobre o ciclo end-to-end.

## Antes de Começar

1. Leia o [`README.md`](../README.md) raiz e o [`docs/README.md`](./README.md) para visão geral
2. **Leia o [`WORKFLOW.md`](./WORKFLOW.md)** — fluxo oficial de execução
3. Para entender a arquitetura: [`arquitetura/ARQUITETURA.md`](./arquitetura/ARQUITETURA.md) e [`arquitetura/DIAGRAMAS.md`](./arquitetura/DIAGRAMAS.md)
4. Para o "o que falta fazer": [`ROADMAP.md`](./ROADMAP.md) — escolha um item da Trilha A, B, C ou D
5. Abra uma issue **antes de codar** se for algo grande, para alinhar abordagem

---

## Setup do Ambiente

```bash
# 1. Fork no GitHub e clone seu fork
git clone https://github.com/SEU_USUARIO/gamehunter.git
cd gamehunter

# 2. Adicione o upstream
git remote add upstream https://github.com/Deivison-Costaa/gamehunter.git

# 3. Abra no Android Studio Hedgehog ou superior
# 4. Sincronize o Gradle (botão "Sync Now" ou)
./gradlew --refresh-dependencies

# 5. Crie sua API key ITAD em isthereanydeal.com/dev/ e configure pela tela Settings do app
./gradlew installDebug
```

---

## Fluxo de Contribuição

```mermaid
flowchart LR
    A[Issue criada<br/>ou item do ROADMAP] --> B[Comentar 'I'll work on this']
    B --> C[Fork + branch]
    C --> D[Código + testes locais]
    D --> E[ktlint + detekt + tests passam]
    E --> F[PR aberta para master]
    F --> G[Review]
    G -->|✅| H[Merge]
    G -->|🔄| D
```

---

## Padrão de Branches

```
master                    # Branch estável; só recebe via PR
└── feature/<descricao>   # Nova feature
└── fix/<descricao>       # Correção de bug
└── docs/<descricao>      # Apenas documentação
└── refactor/<descricao>  # Refatoração sem mudança de comportamento
└── chore/<descricao>     # Build, deps, CI
```

Exemplos:
- `feature/wishlist-steam-sync`
- `fix/keyshop-currency-mismatch`
- `docs/roadmap-trilhas`

---

## Padrão de Commits

> O projeto historicamente usa mensagens em português livre (ex: "documentação", "banner de evento principal da steam"). Recomendação para frente: adotar **Conventional Commits** para facilitar geração de CHANGELOG e versionamento semântico.

### Formato sugerido

```
<tipo>(<escopo opcional>): <descrição curta no imperativo>

[corpo opcional explicando o porquê]

[footer opcional: Refs #123, Breaking Change: ...]
```

### Tipos comuns

| Tipo | Quando usar |
|---|---|
| `feat` | Nova feature visível ao usuário |
| `fix` | Correção de bug |
| `docs` | Apenas documentação |
| `refactor` | Refatoração sem mudança de comportamento |
| `perf` | Ganho de performance |
| `test` | Adição ou correção de testes |
| `chore` | Manutenção (build, deps, CI) |
| `style` | Formatação, ktlint (sem mudança lógica) |

### Exemplos

```
feat(wishlist): adicionar sync com Steam Wishlist
fix(detail): corrigir desserialização de games/overview/v2
docs(roadmap): adicionar trilha B com novas APIs
refactor(network): extrair RetrofitFactory de NetworkModule
chore(deps): bump compose-bom para 2025.01.00
```

---

## Estilo de Código

### Kotlin

- Estilo oficial Kotlin (`kotlin.code.style=official` em `gradle.properties`)
- Validado com **ktlint** e **detekt** (já configurados)

```bash
./gradlew ktlintCheck      # Verifica
./gradlew ktlintFormat     # Corrige automaticamente
./gradlew detekt           # Análise estática
```

### Convenções de nomes

| Categoria | Convenção | Exemplo |
|---|---|---|
| Pacote | minúsculo, sem underscore | `com.dealhunter.app.feature.home` |
| Classe | PascalCase | `GameRepositoryImpl` |
| Função | camelCase, verbo | `fun getGamePrices()` |
| Composable | PascalCase | `@Composable fun GameCard()` |
| Variável | camelCase | `val popularDeals` |
| Constante | UPPER_SNAKE_CASE em `companion object` | `const val DEALS_TTL_MS = 5 * 60 * 1000L` |
| Arquivo Kotlin | igual ao top-level type | `GameRepositoryImpl.kt` |

### Estrutura de feature module

Toda nova feature deve seguir:

```
:feature:nova-feature/
├── build.gradle.kts
└── src/main/java/com/dealhunter/app/feature/novafeature/
    ├── presentation/
    │   ├── NovaFeatureScreen.kt
    │   ├── NovaFeatureViewModel.kt
    │   ├── NovaFeatureUiState.kt
    │   └── components/
    └── (sem di/ — Hilt injeta direto via @HiltViewModel)
```

### Regras gerais

- **Sem comentários óbvios** — nomes de identificadores devem dizer o "o quê"; comentários só para "porquê"
- **Sem TODO sem dono** — use issue do GitHub
- **Composable Stateless por padrão** — passar state como param, hoist state no ViewModel
- **Coroutines** — sempre via `viewModelScope`, nunca `GlobalScope`
- **DI via Hilt** — não criar dependências com `new` em produção

---

## Checklist de PR

Cole no template:

```markdown
## O que mudou
<descrição de 2-3 frases>

## Por que mudou
<motivação / link para issue>

## Como testar
1. <passo 1>
2. <passo 2>

## Checklist
- [ ] `./gradlew assembleDebug` compila sem erros
- [ ] `./gradlew test` passa
- [ ] `./gradlew ktlintCheck` sem violações
- [ ] `./gradlew detekt` sem novos issues críticos
- [ ] Testei o fluxo manualmente em emulador/device (API 26+)
- [ ] Atualizei docs em `docs/` se a mudança é visível ao usuário
- [ ] Atualizei `docs/CHANGELOG.md` se merece nota de release
- [ ] Mensagem de commit segue Conventional Commits
- [ ] Considerei acessibilidade (ver `docs/design/ACESSIBILIDADE.md`)
- [ ] Considerei i18n (não hardcodei novas strings em Kotlin) — `docs/design/INTERNACIONALIZACAO.md`
```

---

## Onde Pedir Ajuda

- **Issues** do repositório — para bugs e propostas
- **Discussions** (se habilitar) — para perguntas abertas
- **PR draft** — abra um PR draft cedo e peça feedback parcial; é melhor que codar 2 semanas e descobrir que a abordagem está errada

---

## Reconhecimento

Toda contribuição (código, docs, traduções, design, issues bem escritas) é reconhecida no `CHANGELOG.md` e nos commits. Obrigado!

---

## Veja também

- [WORKFLOW.md](./WORKFLOW.md) — **Fluxo oficial de execução (10 estágios)**
- [README.md](./README.md) — Visão geral
- [ROADMAP.md](./ROADMAP.md) — O que precisa ser feito
- [operacao/TESTES.md](./operacao/TESTES.md) — Padrões de teste
