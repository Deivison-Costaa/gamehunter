# Registro de execução — GameHunter (geral)

- **Status:** Pausado ao fim da Onda 1, aguardando liberação para a Onda 2
- **Branch:** `revisao/2026-12-17-geral` (criada a partir de `fix/crashes`)
- **Commit de base:** `e959680` (só adiciona `docs/revisao/`; o código é idêntico ao de `9b62237`, v1.25.14)
- **Política combinada:** um commit por passo, Conventional Commits em português, IDs no rodapé (`Refs:`), sem coautoria do Claude; parar ao fim de cada onda; sem push nem merge. Aprovadas as ondas 1 a 3 em 2026-12-23. Um `chore(release)` ao fim de cada onda concluída (D12).

## Linha de base (antes da primeira mudança)

| Verificação | Comando | Resultado |
| --- | --- | --- |
| Build | `./gradlew assembleDebug` | OK |
| Testes | `./gradlew testDebugUnitTest --continue` | 101 testes: 79 passam, 22 falham (todos em `core:data`) |
| Linters | `./gradlew detekt ktlintCheck` | OK (detekt com 84 itens em baselines; ktlint sem problemas) |

Comando completo: `./gradlew testDebugUnitTest detekt ktlintCheck assembleDebug --continue` (log da execução em 2026-12-23 igual ao de 2026-12-17).

- **Testes que já falhavam (22):** `ProtonDbRepositoryImplTest` (7), `SteamPlayersRepositoryImplTest` (7), `TwitchRepositoryImplTest` (8), todos por `Method get in android.util.LruCache not mocked`. Corrigidos no passo 1.1.
- **Testes instáveis:** nenhum identificado.
- **Limitações:** sem aparelho nem emulador neste ambiente; testes instrumentados (`androidTest`), FGS, TalkBack, vídeo e Android 8–13 só podem ser verificados pelo usuário com roteiro.

## Decisões do usuário nesta execução

| Decisão | Resposta | Data |
| --- | --- | --- |
| Escopo aprovado | Ondas 1 a 3 | 2026-12-23 |
| D1 Backup | Exportar/importar JSON (Onda 7) | 2026-12-23 |
| D3 Vídeos | Poster com play (Onda 6) | 2026-12-23 |
| D4 Keystore | Só do usuário; sem rotação | 2026-12-23 |
| D7 Jogo grátis | Dispara com `cut = 100` (COR-012) | 2026-12-23 |
| D11 Conteúdo adulto | Padrão sem restrição; opção para desligar | 2026-12-23 |
| D12 Versão | Um bump por onda | 2026-12-23 |
| D2, D5, D6, D8, D9, D10, D13 | Recomendação do plano (premissa) | 2026-12-23 |

## Passos

| Data | Passo | Apontamentos | Commit | Alcance (usos afetados) | Arquivos alterados | Testes executados | Resultado | Impacto (nota curta) |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 2026-12-23 | 1.1 | TST-001 | `80d00c6` | `ProtonDbRepositoryImpl`, `SteamPlayersRepositoryImpl`, `TwitchRepositoryImpl` (únicos usos de `android.util.LruCache`; só `get` e `put`) | `core/data/.../util/LruCache.kt` (novo), 3 repositórios, `LruCacheTest` (novo) | `:core:data:testDebugUnitTest` — 60 ok; suíte completa 108 ok | Corrigido | As 22 falhas da linha de base passam; LRU sincronizado, sem dependência Android |
| 2026-12-23 | 1.2 | DVO-001 | `6046c31` | Só o gatilho do workflow; o upload do APK debug continua só em push para `master` | `.github/workflows/ci.yml` | YAML validado; o CI só prova no GitHub, no primeiro push | Corrigido (a validar no push) | CI passa a rodar em push de qualquer branch e em todo PR |
| 2026-12-23 | 1.3 | DVO-001 | — | Configuração do GitHub | — | — | **Pendente (manual)** | Proteção de `master` exigindo o check "Build & Unit Tests". Altera configuração externa: não executei sem pedido seu |
| 2026-12-23 | 1.4 | TST-003 | `c67b4cc` | `DatabaseModule` (lista de migrações vira `internal ALL_MIGRATIONS`, mesmo comportamento) | `DatabaseModule.kt`, `MigrationChainTest` (novo), `libs.versions.toml`, `core/data/build.gradle.kts` | `MigrationChainTest` 2 ok; mutação de controle (coluna `steamText` com tipo errado na 16→17) fez o teste falhar | Corrigido, **com ajuste do plano** | Cadeia 9→mais recente testada na JVM com `sqlite-jdbc` (dependência só de teste), em vez de `androidTest` que eu não conseguiria rodar aqui. O `androidTest` do plano **não** foi criado |
| 2026-12-23 | 1.5 | DAD-001 | `3a8d5d0` | Só `MIGRATION_2_3`; afeta quem tem banco v1/v2 (hoje trava) | `DatabaseModule.kt`, `MigrationChainTest` | Teste novo falhou antes da correção e passa depois; suíte completa 111 ok | Corrigido | Quem atualiza de v1/v2 deixa de travar e mantém as linhas de `alert_log` |
| 2026-12-23 | 1.6 | CNF-002 | `552024b` | 3 DataStores; coleta de cores dinâmicas no `MainActivity`; `DealsViewModel` | `PreferencesCorruption.kt` (novo), 3 DataStores, `MainActivity.kt`, `ViewMode.kt`, `DealsViewModel.kt`, 2 testes novos | `PreferencesCorruptionTest` 3 ok (inclui controle sem handler lançando `CorruptionException`); `ViewModeTest` 2 ok | Corrigido | Arquivo de preferências corrompido volta aos padrões em vez de travar o app. Escritas sem tratamento (`launchSafe`) ficaram de fora: ver Ocorrências |
| 2026-12-23 | 1.7 | SEG-002 | `b2a52d6` | `IgdbAuthInterceptor`, `ApiKeyRepositoryImpl` (todas as chaves), `SettingsViewModel`; ITAD e GG.deals usam query param (já codificado) | `ApiCredentials.kt` (novo), interceptor, repositório, `SettingsViewModel.kt`, 3 testes novos, `core/network/build.gradle.kts` (mockk) | `ApiCredentialsTest` 5, `IgdbAuthInterceptorTest` 4, `ApiKeyRepositoryImplTest` 5; sem a guarda, o interceptor lança `IllegalArgumentException` (mutação de controle) | Corrigido | Chave colada com espaço ou quebra de linha é gravada limpa; caractere inválido vira "inválida" no card; nunca mais derruba o app |
| 2026-12-23 | 1.8 | CNF-004 | `c9202f3` | `GameDetailViewModel.loadAll`; `getGame` do repositório não foi alterado | `GameDetailViewModel.kt`, `GameDetailViewModelTest` (novo), `feature/game-detail/build.gradle.kts` | `GameDetailViewModelTest` 2 ok; falhava antes com `IllegalStateException` não tratada | Corrigido | Exceção em `getGame` vira estado de erro (com "Tentar novamente") em vez de queda |
| 2026-12-23 | — | — | `103d6f8`, `612593e` | Versão e documentação | `app/build.gradle.kts`, `SettingsScreen.kt`, `docs/CHANGELOG.md` | Suíte completa | Concluído | Bump para 1.25.15 (versionCode 40), conforme D12 |

## Verificação ao fim de cada onda

| Onda | Suíte completa | Comparação com a linha de base | Fluxos críticos | Observações |
| --- | --- | --- | --- | --- |
| 1 | `./gradlew testDebugUnitTest detekt ktlintCheck assembleDebug --continue`: **132 testes, 132 passam, 0 falham, 0 ignorados**; build, detekt e ktlint OK | Linha de base: 101 testes, 22 falhas. Agora: 0 falhas, e as 22 preexistentes foram corrigidas. 0 falhas novas. Avisos de compilação: os 4 já existentes (`GameRepositoryImpl`, `StaggeredAnimation`, `ViewToggleFab`, `MyListScreen`); nenhum em arquivo alterado por esta onda | Migração 2→3 e cadeia 9→21: testadas na JVM. Abertura do app, chaves e detalhe do jogo: **roteiro manual entregue ao usuário**, ainda não verificado em aparelho | O `androidTest` de migração do plano não foi criado (ver passo 1.4) |

## Testes existentes alterados

| Teste | Motivo | Confirmado pelo usuário em |
| --- | --- | --- |

## Ocorrências durante a execução

1. **Ajuste do plano no passo 1.4 (aprovação necessária só se discordar):** o plano previa um `MigrationTest` em `androidTest`. Como não há aparelho neste ambiente, fiz o teste na JVM com `org.xerial:sqlite-jdbc` (dependência só de teste), que roda aqui e no CI. A migração 2→3 não tem schema exportado (o `exportSchema` só passou a valer na v9), então o teste monta a tabela `alert_log` da v2 à mão, a partir da entidade do commit `54e2a2d~1`. As migrações 3→4 a 8→9 continuam sem teste (não há schema JSON para a v3 a v8).
2. **CNF-002, parte não feita:** o plano citava também "escritas sem exceção solta" (`SettingsViewModel`, `MyListViewModel`, `DealsViewModel`). Com o `ReplaceFileCorruptionHandler`, uma escrita só falha por erro de disco (`IOException`). Deixei para a Onda 8 junto com CNF-003 (helper `suspendRunCatching`), para não tratar o mesmo ponto duas vezes.
3. **Passo 1.3 (manual):** a proteção da branch `master` fica com você. Comando sugerido (você roda ou me autoriza): `gh api -X PUT repos/<dono>/<repo>/branches/master/protection` exigindo o check "Build & Unit Tests". Antes, confira no GitHub que o CI passou na branch `revisao/2026-12-17-geral`.
4. **Chave do IGDB:** `saveIgdbCredentials` agora lança `IllegalArgumentException` para caractere inválido (documentado só aqui; a interface `ApiKeyRepository` não mudou). O `SettingsViewModel` captura e mostra "inválida". Nenhum outro chamador existe (grep).

## Encerramento

Pendente.
