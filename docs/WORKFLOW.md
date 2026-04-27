# Workflow — GameHunter

> Ciclo oficial de execução: do item no `ROADMAP.md` até o release publicado no GitHub. **Toda task de implementação segue este documento.** Improviso aqui é dívida técnica.

**Versão coberta:** `v1.8.1`
**Última atualização:** 27/04/2026
**Status:** Vigente

---

## Sumário

- [Visão Geral](#visão-geral)
- [Estágio 1 — Discovery](#estágio-1--discovery)
- [Estágio 2 — Alinhamento](#estágio-2--alinhamento)
- [Estágio 3 — Plano Técnico](#estágio-3--plano-técnico)
- [Estágio 4 — Branch + Issue](#estágio-4--branch--issue)
- [Estágio 5 — Implementação](#estágio-5--implementação)
- [Estágio 6 — Validação Local](#estágio-6--validação-local)
- [Estágio 7 — Documentação](#estágio-7--documentação)
- [Estágio 8 — Versionamento](#estágio-8--versionamento)
- [Estágio 9 — PR + CI](#estágio-9--pr--ci)
- [Estágio 10 — Merge + Tag + Release](#estágio-10--merge--tag--release)
- [Tabelas de Referência](#tabelas-de-referência)
- [Exemplo Completo: A.1 — Stores Funcional](#exemplo-completo-a1--stores-funcional)
- [Anti-padrões](#anti-padrões)

---

## Visão Geral

```mermaid
flowchart TD
    A[1. Discovery<br/>ler ROADMAP] --> B[2. Alinhamento<br/>escolher item + critério]
    B --> C[3. Plano técnico<br/>arquivos, riscos]
    C --> D[4. Branch + Issue<br/>GitHub]
    D --> E[5. Implementação<br/>seguir CONTRIBUTING]
    E --> F[6. Validação local<br/>./gradlew test build]
    F --> G[7. Documentação<br/>CHANGELOG + ROADMAP]
    G --> H[8. Versionamento<br/>SemVer bump]
    H --> I[9. PR aberto<br/>CI verde]
    I --> J[10. Merge + Tag<br/>+ GitHub Release]
    J --> K[Próximo item<br/>volta a 1]
    K --> A
```

**Princípios:**
- **PR sempre.** Nada vai pro `master` sem passar por Pull Request, mesmo trabalho solo.
- **SemVer estrito.** Cada PR mergeado bumpa versão imediatamente.
- **CI obrigatório.** PR só pode ser mergeada com CI verde.
- **Conventional Commits.** Toda commit message segue o padrão.
- **Doc atualizada na mesma PR** — não deixe `CHANGELOG`/`ROADMAP` pra "depois".

---

## Estágio 1 — Discovery

**Objetivo:** identificar 2-3 candidatos do `ROADMAP.md` para a próxima task.

**Inputs:**
- `docs/ROADMAP.md` (fonte de verdade do backlog)
- Estado atual do projeto (versão, telas placeholder, dependências em uso vs não-usadas)
- Conversa com o usuário sobre prioridade do momento

**Processo:**

1. Abrir `docs/ROADMAP.md` e listar Quick Wins não concluídos
2. Verificar se há blockers entre itens (ex: D.1 CI/CD destrava todo o resto)
3. Selecionar 2-3 candidatos balanceando:
   - **Impacto pro usuário** (alto / médio / baixo)
   - **Esforço** (🟢 ≤1 dia / 🟡 2-5 dias / 🔴 1+ semana)
   - **Risco técnico** (toca fluxos críticos? muda schema? quebra contrato?)
   - **Dependência** (precisa de outro item antes? precisa de chave nova?)
4. Apresentar tabela ao usuário e **perguntar qual implementar**

**Output:** lista priorizada na conversa, 1 escolha confirmada.

**Template de proposta:**

```markdown
Candidatos do ROADMAP para próxima task:

| ID | Item | Trilha | Esforço | Prós | Contras |
|---|---|---|---|---|---|
| A.1 | Stores funcional | A | 🟢 | Tudo já integrado; encerra placeholder | Baixa visibilidade pro usuário casual |
| C.2 | Material You | C | 🟢 | Diferencial visual Android 12+ | Só ganha quem tem Android 12+ |
| D.6 | Crashlytics | D | 🟢 | Visibilidade de bugs em produção | Adiciona dep externa (Firebase) |

Qual prefere?
```

---

## Estágio 2 — Alinhamento

**Objetivo:** congelar escopo do item escolhido.

**Processo:**

1. Reler a seção do item no `ROADMAP.md`
2. Listar **critérios de aceite** explícitos (cópia/refinamento de "Definição de pronto" do roadmap)
3. Identificar **fora de escopo** — coisas que parecem caber mas ficam pra outra task
4. Confirmar com o usuário se houver dúvida

**Output:** seção "Critérios de aceite" e "Fora de escopo" anotada na conversa (ou no corpo da issue do GitHub no estágio 4).

**Quando perguntar:** se o item do roadmap é vago, se há decisão de UX/UI a fazer, se afeta outras telas.

---

## Estágio 3 — Plano Técnico

**Objetivo:** mapear arquivos, abordagem e riscos antes de codar.

**Processo:**

1. Listar **arquivos a criar/editar** com caminho absoluto
2. Identificar **componentes a reusar** (services, mappers, composables existentes)
3. Listar **riscos** (mudança de schema → migration; mudança de contrato → bump versão lib; novo permission → manifest)
4. Decidir abordagem entre alternativas se houver mais de uma

**Output:** plano curto (no chat ou via plan mode se for grande) com lista de arquivos + abordagem.

**Quando usar plan mode formal:** se a task envolve >5 arquivos novos OU mexe em arquitetura (novo módulo, novo contrato de repositório).

---

## Estágio 4 — Branch + Issue

**Objetivo:** rastreabilidade — toda mudança tem origem documentada.

### 4.1 — Issue no GitHub

Criar via `gh issue create` com template `feature_request` ou `bug_report`. Body deve referenciar o ID do ROADMAP (ex: `Refs: ROADMAP A.1`).

```bash
gh issue create --title "feat(stores): listar lojas reais (ROADMAP A.1)" \
  --body "Implementa ROADMAP A.1 — Stores funcional. ..." \
  --label "trilha-a"
```

### 4.2 — Branch

Padrão de nome:

| Tipo da mudança | Prefixo | Exemplo |
|---|---|---|
| Feature nova | `feature/` | `feature/stores-list-real` |
| Bug fix | `fix/` | `fix/keyshop-currency-mismatch` |
| Documentação | `docs/` | `docs/workflow-and-ci` |
| Refatoração | `refactor/` | `refactor/extract-retrofit-factory` |
| Build/deps/CI | `chore/` | `chore/bump-compose-bom` |
| Performance | `perf/` | `perf/baseline-profile` |

```bash
git checkout master
git pull origin master
git checkout -b feature/stores-list-real
```

**Output:** branch criada localmente, issue aberta no GitHub.

---

## Estágio 5 — Implementação

**Objetivo:** escrever o código.

**Regras (resumo do `CONTRIBUTING.md`):**

- Seguir Clean Architecture: `core:domain` puro Kotlin; UI no feature module; lógica no `core:data` (repositórios)
- Hilt para DI — sem `new` em produção
- Composable stateless por padrão; state hoisted no ViewModel
- Coroutines em `viewModelScope`, nunca `GlobalScope`
- Convenção de nomes (PascalCase classe, camelCase função, UPPER_SNAKE constante)
- **Sem comentários óbvios** — só explicar "por quê" não "o quê"
- **Sem TODO sem dono** — usar issue do GitHub
- **Sem hardcode de strings em Kotlin** — sempre `strings.xml` (até i18n estar plenamente extraída, manter convenção pra novas strings)

**Output:** código funcionando localmente.

---

## Estágio 6 — Validação Local

**Objetivo:** garantir que o que vai pro PR já passa nos checks.

```bash
# Stack atual
./gradlew testDebugUnitTest        # roda testes unitários
./gradlew assembleDebug            # build do debug
./gradlew installDebug             # instala no emulator/device
```

**Quando ktlint/detekt estiverem ativados (item D.16 do roadmap):**
```bash
./gradlew ktlintCheck
./gradlew detekt
```

**Teste manual obrigatório se:**
- Mudança é de UI → testar fluxo no emulador/device
- Mudança toca alertas/notificações → forçar disparo via Settings
- Mudança toca criptografia → testar reinstalação para validar recuperação

**Output:** todos os checks verdes localmente. Se algum falhar, voltar ao estágio 5.

---

## Estágio 7 — Documentação

**Objetivo:** docs nunca ficam desatualizadas em relação ao código.

**Sempre atualizar:**

- `docs/CHANGELOG.md` — entrada nova com versão e data, formato Keep a Changelog (PT-BR)
- `docs/ROADMAP.md` — marcar item como ✅ com link pro PR

**Atualizar conforme aplicável:**

| Mudança | Doc a atualizar |
|---|---|
| Nova tela ou feature visível | `FEATURES.md`, `TELAS_E_FLUXOS.md` |
| Nova navegação ou deep link | `TELAS_E_FLUXOS.md` |
| Nova API integrada | `api/CONTRATO_API.md`, `api/INTEGRACOES.md`, `backend/ENDPOINTS.md` |
| Mudança no schema do Room | `backend/BANCO_DE_DADOS.md` |
| Nova permissão ou config de signing | `seguranca/SEGURANCA.md`, `seguranca/PRIVACIDADE.md` |
| Novo componente Compose reutilizável | `design/DESIGN_SYSTEM.md` |
| Nova string visível ao usuário | `design/INTERNACIONALIZACAO.md` (registrar dívida se hardcoded) |
| Novo módulo Gradle | `arquitetura/ARQUITETURA.md`, `operacao/BUILD_VARIANTS.md` |

**Output:** docs sincronizadas com o código. Toda mudança visível ao usuário aparece no CHANGELOG.

---

## Estágio 8 — Versionamento

**Objetivo:** bump SemVer no `app/build.gradle.kts`.

**Regra:**

| Tipo de commit principal | Bump | Exemplo |
|---|---|---|
| `feat:` | **MINOR** | 1.8.1 → 1.9.0 |
| `fix:` | **PATCH** | 1.8.1 → 1.8.2 |
| `feat!:` ou `BREAKING CHANGE:` | **MAJOR** | 1.8.1 → 2.0.0 |
| `chore:`, `docs:`, `refactor:`, `perf:`, `test:`, `ci:` | **PATCH** (se altera artefato instalável) ou **sem bump** (se só afeta meta) | Caso a caso |

**Sempre:** `versionCode = versionCode + 1` (Android exige inteiro estritamente crescente).

**Editar:** `app/build.gradle.kts`

```kotlin
defaultConfig {
    versionCode = 3        // +1
    versionName = "1.9.0"  // bump conforme regra acima
}
```

**Sincronizar:**
- `docs/README.md` — campo "Versão atual"
- `docs/CHANGELOG.md` — header da nova entrada
- Arquivos com `**Versão coberta:**` (`SEGURANCA.md`, `PRIVACIDADE.md`, etc.) — atualizar conforme relevância

**Output:** versão bumpada e documentos sincronizados.

---

## Estágio 9 — PR + CI

**Objetivo:** revisão (mesmo solo) + gate automático antes do merge.

### 9.1 — Commits

Conventional Commits (ver tabela em [Tabelas de Referência](#tabelas-de-referência)).

```bash
git add app/build.gradle.kts docs/CHANGELOG.md docs/ROADMAP.md
git commit -m "feat(stores): listar lojas reais via ITAD (ROADMAP A.1)"
```

### 9.2 — Push + Abrir PR

```bash
git push -u origin feature/stores-list-real
gh pr create --title "feat(stores): listar lojas reais (ROADMAP A.1)" \
  --body "$(cat <<'EOF'
## O que mudou
Implementa Stores funcional reusando endpoints ITAD já integrados.

## Por que mudou
ROADMAP A.1 — Stores era placeholder; encerra "promessa não cumprida".

## Como testar
1. Abrir aba Stores
2. Verificar lista renderizada com logo + nome + contagem
3. Tocar em uma loja → navega para Deals filtrado

## Checklist
- [x] ./gradlew assembleDebug passa
- [x] ./gradlew testDebugUnitTest passa
- [x] Testado em emulador API 26 e device API 34
- [x] CHANGELOG atualizado
- [x] ROADMAP A.1 marcado como concluído
- [x] versionCode/versionName bumpados
EOF
)"
```

### 9.3 — CI

Workflow `.github/workflows/ci.yml` roda em cada PR:
- Setup JDK 17
- Cache Gradle
- `./gradlew testDebugUnitTest assembleDebug`
- Upload de reports em caso de falha

**Regra:** **PR não pode ser mergeada com CI vermelho.** Se falhar, voltar ao estágio 5.

### 9.4 — Auto-revisão

Antes de mergear, ler o próprio diff no GitHub. Procurar:
- Linhas comentadas esquecidas
- `Log.d` com dados sensíveis
- Imports não usados
- Strings hardcoded em Kotlin
- Lógica que poderia estar no `core:domain` em vez do feature

---

## Estágio 10 — Merge + Tag + Release

**Objetivo:** publicar release rastreável.

### 10.1 — Squash merge

```bash
gh pr merge <PR-NUM> --squash --delete-branch
```

> Squash mantém o histórico do `master` linear e legível. Cada merge = 1 commit.

### 10.2 — Tag

```bash
git checkout master
git pull origin master
git tag -a v1.9.0 -m "v1.9.0 — Stores funcional"
git push origin v1.9.0
```

### 10.3 — GitHub Release

```bash
gh release create v1.9.0 \
  --title "v1.9.0 — Stores funcional" \
  --notes "$(awk '/^## \[v1.9.0\]/,/^## \[/' docs/CHANGELOG.md | head -n -1)"
```

(Ou, manual: copiar a seção da versão do `CHANGELOG.md` para o corpo da release no GitHub UI.)

**Output:** Release publicada, tag visível em https://github.com/Deivison-Costaa/gamehunter/releases.

---

## Tabelas de Referência

### Tipo de mudança → branch → commit → bump

| Mudança | Branch | Commit | Bump SemVer |
|---|---|---|---|
| Feature visível ao usuário | `feature/x` | `feat(scope): ...` | MINOR |
| Bug fix | `fix/x` | `fix(scope): ...` | PATCH |
| Refatoração interna | `refactor/x` | `refactor(scope): ...` | PATCH |
| Performance | `perf/x` | `perf(scope): ...` | PATCH |
| Apenas documentação | `docs/x` | `docs(scope): ...` | sem bump (ou PATCH se quiser tag) |
| Build/deps/CI | `chore/x` | `chore(scope): ...` | PATCH se gera novo APK |
| Testes | `test/x` | `test(scope): ...` | sem bump |
| CI/Workflow | `chore/x` | `ci(scope): ...` | PATCH se altera build |
| Breaking change | qualquer | `feat!:` ou `fix!:` | MAJOR |

### Conventional Commits — escopos sugeridos

| Escopo | Quando usar |
|---|---|
| `home`, `search`, `deals`, `detail`, `wishlist`, `collection`, `stores`, `mylist`, `freegames`, `settings` | Mudança em um feature module específico |
| `network` | Retrofit services, interceptors, DTOs |
| `data` | Room, DataStore, repositórios |
| `domain` | Modelos, interfaces de repo |
| `ui` | Design system, componentes Compose compartilhados |
| `notifications` | WorkManager, AlarmManager, alertas |
| `nav` | NavGraph, deep links |
| `ci` | GitHub Actions |
| `deps` | Gradle, libs.versions.toml |

### Comandos `gh` mais úteis

```bash
gh issue create                              # nova issue
gh issue list --label trilha-a               # listar issues por trilha
gh pr create                                 # abrir PR
gh pr checks                                 # status do CI
gh pr merge --squash --delete-branch         # merge + cleanup
gh release create vX.Y.Z                     # criar release
gh run list --branch master --limit 5        # últimas execuções de workflow
```

---

## Exemplo Completo: A.1 — Stores Funcional

Aplicação dos 10 estágios para o item A.1 do ROADMAP.

### 1. Discovery
> "Tenho 3 Quick Wins disponíveis: A.1 (Stores), C.2 (Material You), D.6 (Crashlytics). A.1 é o único que encerra placeholder e não adiciona dep externa. Começo por ele?"

### 2. Alinhamento
**Critério de aceite (do ROADMAP):**
- Lista de lojas com logo, nome, contagem de deals ativos
- Toque navega para Deals filtrado pela loja
- Ordenação por nome ou popularidade

**Fora de escopo:**
- Página individual da loja com histórico próprio (vira A.4 futura)
- Favoritar lojas (vira C.x futura)

### 3. Plano técnico
- Editar `feature/stores/.../StoresScreen.kt` (substituir placeholder)
- Criar `feature/stores/.../StoresViewModel.kt`, `StoresUiState.kt`, `components/StoreCard.kt`
- Reusar `GameRepositoryImpl.getStores()` + `getMostPopular()`
- Reusar deep link `dealHunter://deals?store={storeId}` já registrado em `NavGraph.kt`

### 4. Branch + Issue
```bash
gh issue create --title "feat(stores): listar lojas reais (ROADMAP A.1)" --label "trilha-a"
git checkout -b feature/stores-list-real
```

### 5. Implementação
... código ...

### 6. Validação local
```bash
./gradlew testDebugUnitTest assembleDebug installDebug
# Testar manualmente: aba Stores → tocar em loja → ver Deals filtrado
```

### 7. Documentação
- `docs/CHANGELOG.md`: nova entrada `[v1.9.0] - 2026-MM-DD` com `### Adicionado: tela Stores funcional`
- `docs/ROADMAP.md`: marcar A.1 como ✅ com link pro PR
- `docs/FEATURES.md`: atualizar seção "Stores"
- `docs/TELAS_E_FLUXOS.md`: atualizar diagrama de navegação se houver nova rota

### 8. Versionamento
`app/build.gradle.kts`: `versionCode = 3`, `versionName = "1.9.0"` (MINOR — feature nova)

### 9. PR + CI
```bash
git add . && git commit -m "feat(stores): listar lojas reais via ITAD (ROADMAP A.1)"
git push -u origin feature/stores-list-real
gh pr create ...
# Esperar CI verde
```

### 10. Merge + Tag + Release
```bash
gh pr merge --squash --delete-branch
git checkout master && git pull
git tag -a v1.9.0 -m "v1.9.0 — Stores funcional"
git push origin v1.9.0
gh release create v1.9.0 --title "v1.9.0 — Stores funcional" --notes "$(awk '/^## \[v1.9.0\]/,/^## \[/' docs/CHANGELOG.md | head -n -1)"
```

---

## Anti-padrões

Coisas para **não** fazer:

| Anti-padrão | Por que evitar |
|---|---|
| Commit direto no `master` | Quebra rastreabilidade, pula CI, impede revisão futura |
| PR sem CI verde | Defeats o propósito do gate automático |
| "Vou bumpar versão depois" | Some no histórico — versão sai dessincronizada |
| `--no-verify` no commit | Pula hooks; resolva o que está bloqueando ao invés |
| `git push --force` no master | Reescreve histórico público; só permitido em branches pessoais antes de PR |
| Mergear PR sem atualizar CHANGELOG | Release vira caixa-preta; usuários não sabem o que mudou |
| Vários itens do ROADMAP em uma PR | Difícil revisar, difícil reverter, difícil documentar |
| TODO sem issue linkada | Acumula como dívida invisível |
| Fazer trabalho fora do ROADMAP sem atualizá-lo | Backlog perde valor como fonte de verdade |

---

## Veja também

- [ROADMAP.md](./ROADMAP.md) — Backlog priorizado
- [CONTRIBUTING.md](./CONTRIBUTING.md) — Setup, padrões de código
- [CHANGELOG.md](./CHANGELOG.md) — Histórico de versões
- [operacao/DEPLOY.md](./operacao/DEPLOY.md) — Build de release, signing, Play Store
