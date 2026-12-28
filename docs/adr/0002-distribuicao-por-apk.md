# 0002 — Distribuição só por APK assinado; debug convive com release

**Contexto.** O app é distribuído a um círculo pequeno, direto por APK, sem loja.

**Decisão.** O build **debug** tem `applicationIdSuffix ".debug"` e chave debug padrão; só o **release** usa a keystore do projeto (`local.properties`, fora do git). Os dois instalam lado a lado, com dados separados. O release tem R8 + shrink de recursos; o CI roda ktlint, detekt, testes, `assembleDebug` e gitleaks.

**Consequências.** O app de uso diário é o release assinado; trocar de chave de assinatura obriga a reinstalar. Sem Play Store, não há atualização automática: a versão vem do APK (`versionName`/`versionCode` em `app/build.gradle.kts`, lidos em runtime pela tela de Configurações).
