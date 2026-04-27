# Build e Deploy — GameHunter

**Última atualização:** 27/04/2026  
**Responsável:** Deivison Costa

---

## Sumário

- [Ambientes](#ambientes)
- [Pré-requisitos de Build](#pré-requisitos-de-build)
- [Comandos de Build](#comandos-de-build)
- [Signing (Release)](#signing-release)
- [Variáveis e Configurações](#variáveis-e-configurações)
- [Testes e Qualidade](#testes-e-qualidade)
- [ProGuard / R8](#proguard--r8)
- [Troubleshooting](#troubleshooting)

---

## Ambientes

| Ambiente | Variante | Minificação | Depuração | Uso |
|---|---|---|---|---|
| Desenvolvimento | `debug` | Não | Sim (LeakCanary ativo) | Desenvolvimento local |
| Produção | `release` | Sim (R8) | Não | Distribuição final (APK assinado) |

---

## Pré-requisitos de Build

- **Android Studio** Hedgehog (2023.1.1) ou superior
- **JDK 11** (embutido no Android Studio — usar o bundled JDK)
- **Android SDK** com:
  - Build Tools 35.0.0
  - Platform Android 35 (API 35)
  - Platform Android 26 (API 26) — mínimo
- **Gradle** 8.x (gerenciado pelo wrapper — não instalar separadamente)

---

## Comandos de Build

```bash
# Build APK debug
./gradlew assembleDebug

# Instalar no dispositivo/emulador conectado (debug)
./gradlew installDebug

# Build APK release (requer signing configurado)
./gradlew assembleRelease

# Build todos os flavors
./gradlew assemble

# Limpar build cache
./gradlew clean

# Sincronizar dependências
./gradlew --refresh-dependencies

# Ver todas as tasks disponíveis
./gradlew tasks
```

**Localização dos APKs gerados:**
- Debug: `app/build/outputs/apk/debug/app-debug.apk`
- Release: `app/build/outputs/apk/release/app-release.apk`

---

## Signing (Release)

O build de release requer uma **keystore** para assinatura. Configure em `app/build.gradle.kts`:

```kotlin
android {
    signingConfigs {
        create("release") {
            storeFile = file(System.getenv("KEYSTORE_PATH") ?: "keystore.jks")
            storePassword = System.getenv("KEYSTORE_PASS") ?: ""
            keyAlias = System.getenv("KEY_ALIAS") ?: ""
            keyPassword = System.getenv("KEY_PASS") ?: ""
        }
    }
    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
        }
    }
}
```

**Via variáveis de ambiente (recomendado para CI):**

```bash
export KEYSTORE_PATH=/path/to/keystore.jks
export KEYSTORE_PASS=senha_da_keystore
export KEY_ALIAS=alias_da_chave
export KEY_PASS=senha_da_chave

./gradlew assembleRelease
```

> ⚠️ **Nunca** commite o arquivo `.jks` ou senhas no repositório. Armazene em cofre de senhas.

**Criar nova keystore (se necessário):**

```bash
keytool -genkey -v \
  -keystore gamehunter.jks \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000 \
  -alias gamehunter
```

---

## Variáveis e Configurações

O GameHunter não usa variáveis de ambiente em runtime — toda configuração é feita pelo usuário dentro do app (tela de Configurações). As API keys são gerenciadas via `EncryptedSharedPreferences` em tempo de execução.

**BuildConfig** (para flags de build, se necessário):

```kotlin
// Em app/build.gradle.kts
buildConfigField("String", "ITAD_BASE_URL", "\"https://api.isthereanydeal.com/\"")
```

---

## Testes e Qualidade

### Testes unitários

```bash
# Rodar todos os testes unitários (JVM)
./gradlew test

# Rodar testes de um módulo específico
./gradlew :core:data:test
./gradlew :feature:game-detail:test

# Gerar relatório de cobertura
./gradlew testDebugUnitTestCoverage
```

### Testes instrumentados (Android)

```bash
# Requer dispositivo/emulador conectado
./gradlew connectedAndroidTest

# Módulo específico
./gradlew :core:data:connectedAndroidTest
```

### Detekt (análise estática)

```bash
# Verificar problemas de código
./gradlew detekt

# Relatório gerado em: build/reports/detekt/
```

### KtLint (formatação)

```bash
# Verificar formatação
./gradlew ktlintCheck

# Corrigir automaticamente
./gradlew ktlintFormat
```

**Checklist antes de commit:**
- [ ] `./gradlew assembleDebug` compila sem erros
- [ ] `./gradlew test` passa todos os testes unitários
- [ ] `./gradlew detekt` sem novos problemas críticos
- [ ] `./gradlew ktlintCheck` sem violações

---

## ProGuard / R8

O R8 é ativado no build release (`minifyEnabled = true`, `shrinkResources = true`).

**Arquivo de regras:** `app/proguard-rules.pro`

Regras principais incluídas:

| Biblioteca | Regra |
|---|---|
| Kotlin metadata | `keep class kotlin.Metadata` |
| Hilt | Entry points preservados |
| Retrofit + OkHttp | Assinaturas e atributos de exceção preservados |
| kotlinx.serialization | Serializers e companions preservados |
| Room | Entidades e DAOs preservados |
| Media3 / ExoPlayer | Classes de player preservadas |
| JavaMail (android-mail) | Providers de mail preservados |
| Firebase | Config do Firebase preservada |
| WorkManager | Workers (CoroutineWorker, ListenableWorker) preservados |
| Coil 3 | Image loaders e fetchers preservados |
| Process Phoenix | Classe principal preservada |

**Attributes preservados:** `SourceFile`, `LineNumberTable` — permite rastrear stack traces em produção.

---

## Troubleshooting

### Erro de KSP ao compilar com Hilt

**Sintoma:** `error: [Hilt] ... cannot find symbol` ou `KSP: cannot resolve`  
**Causa:** Cache de KSP desatualizado após mudança em módulos  
**Solução:**
```bash
./gradlew clean
./gradlew --stop  # Para o daemon Gradle
./gradlew assembleDebug
```

### Room schema incompatível após mudança de entidade

**Sintoma:** `IllegalStateException: Room cannot verify the data integrity`  
**Causa:** Versão do banco não foi incrementada após alterar uma entidade Room  
**Solução:**
1. Incrementar `version` em `DealHunterDatabase.kt`
2. Adicionar `Migration(oldVersion, newVersion)` com o SQL necessário
3. Ou usar `.fallbackToDestructiveMigration()` em desenvolvimento (apaga dados)

### Crash com `SecurityException` ao acessar EncryptedSharedPreferences

**Sintoma:** App crasha ao iniciar com `SecurityException: Could not decrypt value`  
**Causa:** Arquivo de preferências criptografadas corrompido (ex: reinstalação, reset do Keystore)  
**Solução:** O `ApiKeyDataStore` trata automaticamente — deleta e recria o arquivo. O usuário precisará reinserir as chaves.

### Build release falha com `signing not configured`

**Sintoma:** `> Task :app:packageRelease FAILED` — `Keystore file not found`  
**Causa:** Variáveis de ambiente de signing não configuradas  
**Solução:** Configurar as variáveis `KEYSTORE_PATH`, `KEYSTORE_PASS`, `KEY_ALIAS`, `KEY_PASS` ou editar `build.gradle.kts` com os valores diretos (apenas localmente).

### LeakCanary detecta leak em produção

**Sintoma:** Notificação de memory leak no device de desenvolvimento  
**Causa:** Referência mantida após ciclo de vida encerrado  
**Solução:** O LeakCanary só está ativo no build `debug`. Analisar o heap dump exibido na notificação. Comum em `Bitmap`, `Context` ou `ViewModel` não liberados corretamente.
