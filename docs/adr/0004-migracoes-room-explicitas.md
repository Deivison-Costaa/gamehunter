# 0004 — Migrações do Room explícitas, testadas na JVM

**Contexto.** O banco guarda a Minha Lista e os alertas do usuário; um downgrade ou uma migração errada apagaria tudo.

**Decisão.** Toda mudança de esquema tem `Migration` explícita em `DatabaseModule` e o schema JSON exportado em `core/data/schemas/`. O `MigrationChainTest` roda a cadeia (9→última) num SQLite em memória (JDBC) e compara com o schema exportado, além de casos com linhas reais. Só o **downgrade** recria o banco. Tabelas sem uso saem com `DROP TABLE IF EXISTS` numa migração própria (22→23).

**Consequências.** Sem aparelho dá para provar a migração no CI. Toda migração nova exige o teste e o JSON; migração não tem volta.
