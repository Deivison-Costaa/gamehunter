# Build Variants — GameHunter

> Referência de configurações de build do projeto. Complementa [`DEPLOY.md`](./DEPLOY.md) com foco em variantes, ProGuard e estrutura do Gradle multi-módulo.

**Última atualização:** 27/04/2026

---

## Sumário

- [Visão Geral](#visão-geral)
- [Build Types](#build-types)
- [BuildConfig Fields](#buildconfig-fields)
- [Multi-módulo Gradle](#multi-módulo-gradle)
- [ProGuard / R8](#proguard--r8)
- [Otimizações de Build](#otimizações-de-build)
- [APK vs App Bundle (AAB)](#apk-vs-app-bundle-aab)
- [Próximas Variantes Recomendadas](#próximas-variantes-recomendadas)

---

## Visão Geral

O projeto não usa **product flavors** (apenas build types). Toda configuração específica do usuário (API keys, modo de notificação) é em runtime via DataStore — não há `BuildConfig` para credenciais.

| Variante | App ID | Debuggable | Minified | LeakCanary |
|---|---|---|---|---|
| `debug` | `com.dealhunter.app.debug` | ✅ | ❌ | ✅ |
| `release` | `com.dealhunter.app` | ❌ | ✅ (R8) | ❌ |

> O `applicationIdSuffix = ".debug"` permite ter debug e release instalados lado a lado.

---

## Build Types

### `debug`

```kotlin
// app/build.gradle.kts (trecho real)
buildTypes {
    debug {
        applicationIdSuffix = ".debug"
        isDebuggable = true
        // sem minification → builds mais rápidos
    }
}
```

**Características:**
- Logs Timber em modo verbose
- LeakCanary monitorando vazamentos
- Stack traces completos
- Permite hot-reload de Compose

### `release`

```kotlin
buildTypes {
    release {
        isMinifyEnabled = true
        isShrinkResources = true
        proguardFiles(
            getDefaultProguardFile("proguard-android-optimize.txt"),
            "proguard-rules.pro"
        )
        signingConfig = signingConfigs.getByName("release")
    }
}
```

**Características:**
- R8 ativo (minificação + obfuscação + shrink de recursos)
- Stack traces precisam de mapping file (`app/build/outputs/mapping/release/mapping.txt`) para deobfuscação
- LeakCanary não é incluído

---

## BuildConfig Fields

Atualmente **não há `buildConfigField`** definido — todas as URLs base ficam hard-coded nos `@GET`/`@POST` dos serviços Retrofit.

**Sugestão futura:** centralizar URLs em BuildConfig para facilitar swap em testes.

```kotlin
// Exemplo de evolução
android {
    buildFeatures {
        buildConfig = true
    }
    defaultConfig {
        buildConfigField("String", "ITAD_BASE_URL", "\"https://api.isthereanydeal.com/\"")
        buildConfigField("String", "GG_DEALS_BASE_URL", "\"https://gg.deals/api/\"")
    }
}
```

---

## Multi-módulo Gradle

### Estrutura

```
GameHunter/
├── app/                            # Application module
├── core/
│   ├── domain/                     # Java/Kotlin library (sem deps Android)
│   ├── data/                       # Android library
│   ├── network/                    # Android library
│   ├── ui/                         # Android library (Compose)
│   └── notifications/              # Android library
└── feature/
    ├── home/                       # Android library (Compose)
    ├── search/
    ├── deals/
    ├── game-detail/
    ├── my-list/
    ├── free-games/
    ├── settings/
    ├── wishlist/
    ├── collection/
    ├── stores/
    └── media-viewer/
```

### Convenções

- **`:app`** → módulo Android Application (único)
- **`:core:domain`** → Java/Kotlin library pura, **sem dependências Android**
- **`:core:*` (data, network, ui, notifications)** → Android libraries
- **`:feature:*`** → Android libraries Compose, cada uma autossuficiente (Screen + ViewModel + UiState)

### Catalog de versões

Todas as versões em `gradle/libs.versions.toml` (Gradle Version Catalog). Para adicionar dependência nova:

```toml
[versions]
nova-lib = "1.2.3"

[libraries]
nova-lib = { group = "com.example", name = "nova-lib", version.ref = "nova-lib" }
```

E referencie no `build.gradle.kts` do módulo:
```kotlin
implementation(libs.nova.lib)
```

---

## ProGuard / R8

**Arquivo:** `app/proguard-rules.pro` (70 linhas).

### Regras críticas

| Categoria | Regra (resumo) | Por quê |
|---|---|---|
| Source info | `-keepattributes SourceFile,LineNumberTable` | Permite stack trace deobfuscado no Crashlytics |
| Kotlin metadata | `-keep class kotlin.Metadata` | Reflexão Kotlin |
| Hilt | `-keep class * extends dagger.hilt.android.lifecycle.HiltViewModel` | DI runtime |
| Retrofit | `-keepattributes Signature, InnerClasses, EnclosingMethod` | Generics em interfaces |
| OkHttp | `-dontwarn okhttp3.internal.platform.**` | Plataformas opcionais |
| kotlinx.serialization | `-keepclassmembers class * { *** Companion; }` | Serializers em companions |
| Room | `-keep class * extends androidx.room.RoomDatabase` | Generated DAOs |
| Media3 / ExoPlayer | `-keep class androidx.media3.** { *; }` | Renderers carregados via reflexão |
| JavaMail | `-keep class com.sun.mail.** { *; }` | Providers SMTP |
| Coil 3 | `-keep class coil3.** { *; }` | Fetchers via SPI |
| Process Phoenix | `-keep class com.jakewharton.processphoenix.** { *; }` | Restart do app |

### Verificar tamanho do APK

```bash
./gradlew assembleRelease
ls -lh app/build/outputs/apk/release/app-release.apk
```

### Inspecionar conteúdo do APK

Android Studio → **Build > Analyze APK** → arrastar o `.apk`.

---

## Otimizações de Build

Configurações em `gradle.properties` (já habilitadas):

| Opção | Valor | Benefício |
|---|---|---|
| `org.gradle.parallel` | `true` | Builda módulos em paralelo |
| `org.gradle.caching` | `true` | Reaproveita outputs entre builds |
| `org.gradle.configureondemand` | `true` | Configura só módulos modificados |
| `org.gradle.jvmargs` | `-Xmx4096m` | Heap maior — necessário com KSP+Hilt |
| `kotlin.code.style` | `official` | ktlint segue estilo Kotlin oficial |
| `android.nonTransitiveRClass` | `true` | R class não transitivo (acelera builds) |
| `android.useAndroidX` | `true` | AndroidX em todo o projeto |

### Tempo de build esperado (Ryzen 5 + SSD)

| Comando | Cold | Cached |
|---|---|---|
| `./gradlew assembleDebug` | ~2 min | ~25 s |
| `./gradlew assembleRelease` | ~4 min | ~1 min |
| `./gradlew :feature:home:assembleDebug` | ~40 s | ~10 s |

---

## APK vs App Bundle (AAB)

### APK (atual)

```bash
./gradlew assembleRelease
# Saída: app/build/outputs/apk/release/app-release.apk
```

Bom para testes e distribuição lateral. Ruim para Play Store (não suporta Dynamic Delivery).

### AAB (recomendado para Play Store)

```bash
./gradlew bundleRelease
# Saída: app/build/outputs/bundle/release/app-release.aab
```

**Vantagens:**
- Play Store gera APKs específicos por device (~30-40% menores)
- Suporte a Dynamic Feature Modules
- Asset packs e Play Asset Delivery

**Para subir na Play Store:** usar AAB; o Play Console converte em APKs por dispositivo.

---

## Próximas Variantes Recomendadas

> Tracked no [ROADMAP](../ROADMAP.md) — Trilha D.

| Variante | Justificativa |
|---|---|
| **`benchmark`** | Build sem debugging para Macrobenchmark (Baseline Profiles) |
| **Flavor `playstore` vs `github`** | Distribuir versão com FCM/Crashlytics na Play Store e versão "limpa" no GitHub Releases |
| **Build cache remoto (Gradle Enterprise)** | Acelerar CI quando colaboradores entrarem |

---

## Veja também

- [DEPLOY.md](./DEPLOY.md) — Comandos de build, signing e troubleshooting
- [TESTES.md](./TESTES.md) — Estado e plano de testes
- [../seguranca/SEGURANCA.md](../seguranca/SEGURANCA.md) — ProGuard como camada defensiva
