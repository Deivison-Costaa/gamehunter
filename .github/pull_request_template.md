## O que mudou

<!-- 2-3 frases descrevendo a mudança -->

## Por que mudou

<!-- Motivação. Linkar issue ou item do ROADMAP, ex: "Refs: ROADMAP A.1" -->

Refs: ROADMAP <ID>
Closes: #<issue>

## Como testar

1.
2.
3.

## Checklist

- [ ] `./gradlew assembleDebug` compila sem erros
- [ ] `./gradlew testDebugUnitTest` passa
- [ ] Testei o fluxo manualmente em emulador/device (API 26+)
- [ ] Atualizei `docs/CHANGELOG.md` com a mudança
- [ ] Marquei item correspondente no `docs/ROADMAP.md` como ✅ (se aplicável)
- [ ] Atualizei outros docs em `docs/` afetados (`FEATURES.md`, `TELAS_E_FLUXOS.md`, etc.)
- [ ] Docs atualizadas junto com o código: `CLAUDE.md` (módulos, versão do banco, convenções), `BANCO_DE_DADOS.md` se mexeu em tabela/migração, e um ADR em `docs/adr/` se a decisão é estrutural
- [ ] Bumpei `versionCode` e `versionName` em `app/build.gradle.kts` conforme [WORKFLOW.md](../docs/WORKFLOW.md#estágio-8--versionamento)
- [ ] Mensagem de commit segue [Conventional Commits](https://www.conventionalcommits.org/)
- [ ] Considerei acessibilidade (ver `docs/design/ACESSIBILIDADE.md`)
- [ ] Não hardcodei novas strings em Kotlin (ver `docs/design/INTERNACIONALIZACAO.md`)
