# Decisões de arquitetura (ADR)

Uma página por decisão, curta: contexto, decisão, consequências. Mudou a decisão? Crie um ADR novo que **substitui** o
antigo (não reescreva o histórico). Origem: revisão geral de 2026-12 (`docs/revisao/2026-12-17-geral/`).

| # | Decisão | Estado |
| --- | --- | --- |
| [0001](0001-alertas-alarmmanager-workmanager.md) | Alertas de preço por AlarmManager + WorkManager, sem FCM | Aceito |
| [0002](0002-distribuicao-por-apk.md) | Distribuição só por APK assinado; debug convive com release | Aceito |
| [0003](0003-regras-de-preco-no-dominio.md) | Regras de preço vivem em `core:domain` | Aceito |
| [0004](0004-migracoes-room-explicitas.md) | Migrações do Room explícitas, testadas na JVM | Aceito |
| [0005](0005-cancelamento-de-corrotinas.md) | `suspendRunCatching` e cancelamento sempre propagado | Aceito |
| [0006](0006-app-so-escuro.md) | App só escuro, cores dinâmicas só no destaque | Aceito |
| [0007](0007-backup-json-sem-segredos.md) | Backup em JSON versionado, sem chaves de API | Aceito |
