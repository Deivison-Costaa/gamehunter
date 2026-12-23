# Segurança — GameHunter

> Modelo de ameaças, controles aplicados e gaps conhecidos. Documento focado em **segurança técnica** (criptografia, ProGuard, comunicação). Para coleta e tratamento de dados pessoais ver [PRIVACIDADE.md](./PRIVACIDADE.md).

**Versão coberta:** `v1.25.17`
**Última atualização:** 23/12/2026 (revisão geral `docs/revisao/2026-12-17-geral`)

---

## Sumário

- [Modelo de Ameaças](#modelo-de-ameaças)
- [Controles em Vigor](#controles-em-vigor)
- [Armazenamento de Chaves de API](#armazenamento-de-chaves-de-api)
- [Comunicação de Rede](#comunicação-de-rede)
- [Ofuscação e Hardening](#ofuscação-e-hardening)
- [Gaps Conhecidos](#gaps-conhecidos)
- [Checklist por Release](#checklist-por-release)

---

## Modelo de Ameaças

| Ameaça | Probabilidade | Impacto | Status |
|---|---|---|---|
| Vazamento de API Key do usuário em backup do dispositivo | Baixa | Alto (uso indevido da quota) | ✅ Mitigado (criptografia AES-256) |
| Interceptação MITM de tráfego HTTPS (cafés, hotspots) | Baixa | Médio (chave em query param) | ⚠️ Parcial (HTTPS válido, mas sem certificate pinning) |
| Reverse engineering do APK | Média | Baixo (não há lógica proprietária) | ✅ ProGuard/R8 ofusca |
| Conta de usuário comprometida | N/A | N/A | ✅ App não tem contas |
| SQL injection em filtros | Muito baixa | Médio | ✅ Room (queries parametrizadas) |
| Deep link malicioso abre tela com dados injetados | Baixa | Baixo | ⚠️ Validação básica (gameId é UUID) |
| Push spoofing | N/A | N/A | ✅ Notifications são 100% locais |
| Permissão concedida usada para fim diferente | Muito baixa | Baixo | ✅ Permissões mínimas |

---

## Controles em Vigor

### 1. Criptografia em repouso (API Keys)

**Lib:** `androidx.security:security-crypto` 1.1.0-alpha06
**Arquivo:** `core/data/.../datastore/ApiKeyDataStore.kt`

```kotlin
private val masterKey = MasterKey.Builder(context)
    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
    .build()

private val prefs = EncryptedSharedPreferences.create(
    context,
    "dealhunter_api_keys",
    masterKey,
    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
)
```

| Camada | Algoritmo |
|---|---|
| MasterKey (no Keystore) | AES256-GCM |
| Criptografia de chaves de SharedPrefs | AES256-SIV (determinístico — permite buscar) |
| Criptografia de valores de SharedPrefs | AES256-GCM (autenticada) |

**Localização do arquivo:** diretório privado do app (`/data/data/com.dealhunter.app[.debug]/shared_prefs/dealhunter_api_keys.xml`) — inacessível sem root.

### 2. Recuperação de corrupção

```
1. Tenta abrir EncryptedSharedPreferences
   ↓ falha
2. Corrupção real (AEAD ilegível, keyset inválido, Keystore invalidado)?
   → apaga o arquivo UMA vez e tenta de novo
   Falha transitória (I/O, Keystore ocupado)?
   → tenta de novo até 3 vezes, com espera, SEM apagar nada
3. Ainda não abre?
   → armazenamento só em memória: as chaves valem até fechar o app,
     Configurações mostra um aviso, e NADA é gravado em texto puro
```

Chaves que versões antigas deixaram em `dealhunter_api_keys_plain.xml` são migradas para o armazenamento cifrado na primeira abertura bem-sucedida e o arquivo antigo é apagado (`SEG-004`).

### Teste de chaves (`SEG-003`)

"Testar" uma chave **não grava nada**: a chave candidata vai só na requisição de teste (cabeçalho interno `X-Credential-Override-*`, consumido e removido pelos interceptors; nunca vai para a rede). 401/403 = "inválida"; falha de rede ou 5xx = "não foi possível validar".

### 3. Backup do Android

**Arquivo:** `app/src/main/res/xml/backup_rules.xml` e `data_extraction_rules.xml`

Configurações decidem o que vai (ou não) para o backup automático Google Drive:

- ❌ **Excluído:** `dealhunter_api_keys.xml` e `dealhunter_api_keys_plain.xml` (chaves de API)
- ❌ **Excluído:** `dealhunter.db`, `dealhunter.db-shm`, `dealhunter.db-wal` (banco Room)
- ❌ **Excluído:** `datastore/` (preferências do DataStore)

> As chaves de API dependem do Android Keystore do device de origem — restaurar em outro device causaria crash de decriptografia. Por isso **nenhum dado é incluído no backup** nesta versão. (A revisão geral, passo 7.9, prevê exportar/importar em JSON e rever as exclusões do banco.)

---

## Armazenamento de Chaves de API

| Chave | Sensibilidade | Backup automático | Reutilizável fora do app? |
|---|---|---|---|
| `itad_key` | Média | Não (excluída) | Sim (qualquer cliente HTTP) |
| `gg_deals_key` | Média | Não | Sim |
| `rawg_key` | Baixa (quota generosa) | Não | Sim |
| `igdb_client_id` + `igdb_token` | Baixa | Não | Sim |
| `steam_key` | Alta (vinculada à conta Steam do usuário) | Não | Sim — pode ser usada para acessar dados Steam do dono |

> Recomenda-se que o usuário **revogue/regere** chaves periodicamente (especialmente Steam Web API), e jamais compartilhe screenshots da tela de Settings com chaves visíveis.

---

## Comunicação de Rede

| Aspecto | Status | Detalhe |
|---|---|---|
| HTTPS obrigatório | ✅ | Todas as base URLs são `https://` |
| Validação de certificado TLS | ✅ | OkHttp default (CA store do Android) |
| **Certificate pinning** | ❌ | Não implementado — gap conhecido |
| Cleartext traffic | ❌ | `android:usesCleartextTraffic` não declarado (default = false em targetSdk 28+) |
| Network Security Config | ⚠️ | Não há `network_security_config.xml` customizado |
| Logs de request/response em produção | ✅ | `HttpLoggingInterceptor.Level.NONE` em release, `BASIC` em debug com `redactHeader` para `Authorization`/`Client-ID` |

### Recomendação (futura)

Adicionar `res/xml/network_security_config.xml`:
```xml
<network-security-config>
    <base-config cleartextTrafficPermitted="false">
        <trust-anchors>
            <certificates src="system" />
        </trust-anchors>
    </base-config>
    <!-- Pinning para hosts críticos -->
    <domain-config>
        <domain includeSubdomains="true">api.isthereanydeal.com</domain>
        <pin-set expiration="2027-01-01">
            <pin digest="SHA-256">FINGERPRINT_AQUI</pin>
        </pin-set>
    </domain-config>
</network-security-config>
```

---

## Ofuscação e Hardening

### R8 / ProGuard

- Ativado em `release` (`isMinifyEnabled = true`)
- Regras em `app/proguard-rules.pro`
- `-keepattributes SourceFile,LineNumberTable` — permite stack traces deobfuscados, **mas o `mapping.txt` precisa ser preservado** após cada release para uso no Crashlytics

### Componentes exportados

`AndroidManifest.xml`:

| Componente | `exported` | Justificativa |
|---|---|---|
| `MainActivity` | `true` | Launcher + deep links |
| `BootReceiver` | `false` | Apenas system broadcast `BOOT_COMPLETED` |
| `PriceAlertAlarmReceiver` | `false` | Apenas AlarmManager interno |

### Permissões mínimas

Sem permissões "perigosas" desnecessárias. Lista completa:
- `INTERNET` (rede)
- `ACCESS_NETWORK_STATE` (verificar conexão)
- `POST_NOTIFICATIONS` (Android 13+)
- `VIBRATE` (notificações)
- `FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_DATA_SYNC` (a verificação de alertas tenta rodar em primeiro plano; opcional)
- `RECEIVE_BOOT_COMPLETED` (reagendar alarmes)
- `SCHEDULE_EXACT_ALARM` (Android 12) + `USE_EXACT_ALARM` (Android 13+ — concedida em instalação)
- `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` (alertas confiáveis)
- `WRITE_EXTERNAL_STORAGE` (apenas SDK ≤ 28, legado)

> `READ_EXTERNAL_STORAGE` foi removido (sem uso real no código). Não há `READ_CONTACTS`, `LOCATION`, `CAMERA`, `RECORD_AUDIO`, `READ_PHONE_STATE` etc. — escopo limpo.

---

## Gaps Conhecidos

| Gap | Severidade | Notas |
|---|---|---|
| **Sem certificate pinning** | Média | Em redes hostis (cafés, captive portals) um MITM pode interceptar query params com chaves |
| **`security-crypto` em alpha** | Baixa | Acompanhar release estável; tem fallbacks |
| **`mapping.txt` não é preservado em CI** | Média | Sem isso, stack traces de produção ficam ofuscados |
| **Sem teste de fuzz em deep links** | Baixa | gameId nulo/vazio é tratado (`nullable = true` + guard no ViewModel), mas gameId com caracteres especiais não foi testado |

### Controles adicionados pela revisão geral (1.25.15–1.25.17)

- Debug assinado com a chave debug de cada máquina e `applicationIdSuffix ".debug"`; `*.jks` e `*.p12` no `.gitignore` (`SEG-001`)
- Links externos só `http`/`https` (`isSafeWebUrl`); `intent:`, `file:`, `content:`, `javascript:` recusados (`SEG-005`)
- PendingIntent de notificação e atalhos estáticos restritos ao próprio pacote (`SEG-006`)
- FileProvider limitado a `files/diagnostics/`; log de falhas gravado de forma atômica (`SEG-007`)
- Teclado de senha sem autocorreção nos campos de chave e `FLAG_SECURE` na tela de Configurações (`SEG-008`)
- CI com `permissions: contents: read`, ações fixadas por SHA e varredura de segredos (gitleaks) (`DVO-003`)

> Gaps já resolvidos: logs OkHttp `NONE` em release (v1.19.0); backup rules corretamente excluindo chaves e banco (v1.19.0); `READ_EXTERNAL_STORAGE` removido (v1.19.0).

---

## Checklist por Release

Antes de assinar um build de produção:

- [ ] Bumped `versionCode` e `versionName`
- [ ] Mapping file de R8 arquivado (para deobfuscar crashes)
- [ ] `HttpLoggingInterceptor.Level.NONE` ou `BASIC` (nunca `BODY` em release)
- [ ] Nenhum `Log.d/println` com dados sensíveis
- [ ] `network_security_config.xml` (se adotado) sem `cleartextTrafficPermitted="true"`
- [ ] `backup_rules.xml` exclui `dealhunter_api_keys`
- [ ] APK rodado em emulador limpo, fluxo de criptografia testado
- [ ] Permissões revistas (nada novo "perigoso" sem justificativa)
- [ ] Dependências auditadas (`./gradlew dependencyUpdates` — verificar CVEs)

---

## Veja também

- [PRIVACIDADE.md](./PRIVACIDADE.md) — O que o app coleta (resposta curta: nada remoto)
- [../api/AUTENTICACAO.md](../api/AUTENTICACAO.md) — Detalhes do fluxo de configuração de chaves
- [../operacao/BUILD_VARIANTS.md](../operacao/BUILD_VARIANTS.md) — ProGuard rules
