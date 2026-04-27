# Internacionalização (i18n) — GameHunter

> Estado atual e plano de extração de strings. Hoje o app suporta apenas **pt-BR**, e quase tudo está hardcoded em Kotlin (não em `strings.xml`).

**Versão coberta:** `v1.8.0`
**Última atualização:** 27/04/2026

---

## Sumário

- [Estado Atual](#estado-atual)
- [O Problema](#o-problema)
- [Plano de Extração](#plano-de-extração)
- [Convenções para Novas Strings](#convenções-para-novas-strings)
- [Idiomas-alvo Sugeridos](#idiomas-alvo-sugeridos)
- [Locale do App vs Locale do Sistema](#locale-do-app-vs-locale-do-sistema)

---

## Estado Atual

| Aspecto | Estado |
|---|---|
| `strings.xml` em `values/` | ✅ Existe — mas tem apenas **1 string**: `<string name="app_name">GameHunter</string>` |
| Pastas `values-en/`, `values-es/` | ❌ Não existem |
| Strings em código (`Text("Buscar")`) | ⚠️ A maioria — todas as labels de UI estão hardcoded |
| Plurais (`<plurals>`) | ❌ Não usados |
| Locale forçado | ❌ Não — segue o do sistema (mas só responde a pt-BR efetivamente) |
| Formatação numérica (preço) | ⚠️ Hardcoded `"R$ %.2f"` em vários lugares — quebra em outras moedas |
| Datas | ⚠️ Format hardcoded `"dd/MM/yyyy"` em alguns lugares |
| Direção LTR/RTL | ❌ Não testado em RTL (árabe, hebraico) |

---

## O Problema

```kotlin
// Espalhado em ~30 arquivos:
Text(text = "Configurações")
Text(text = "Buscar")
Text(text = "Salvar")
Text(text = "Tentar novamente")
Text(text = "Configure sua API Key")
```

**Consequências:**
1. Para mudar "Configurações" → "Configuração", precisa achar e alterar em N lugares
2. Adicionar inglês exige reescrever ~todas as telas
3. Translations services (Crowdin, Weblate) precisam de `strings.xml` — não conseguem pegar literais Kotlin
4. Acessibilidade: `contentDescription = "Voltar"` deveria ser `stringResource(R.string.back)` para suportar TalkBack em outras línguas

---

## Plano de Extração

### Fase 1 — Inventário (1 dia)

Rodar grep para listar todos os literais de UI:

```bash
# Achar todos os Text(text = "...")
rg 'Text\(\s*text\s*=\s*"[^"]+"' --type=kotlin

# Achar contentDescription literais
rg 'contentDescription\s*=\s*"[^"]+"' --type=kotlin
```

Esperado: ~150-200 strings únicas.

### Fase 2 — Extração para `strings.xml` (3-5 dias)

Estratégia incremental, módulo por módulo:

```
core/ui/src/main/res/values/strings.xml         # strings comuns (back, retry, ok, cancel)
feature/home/src/main/res/values/strings.xml    # strings da home
feature/settings/src/main/res/values/strings.xml # strings de settings
...
```

> Cada feature module pode ter seu próprio `strings.xml` — Gradle merge na build.

### Fase 3 — Substituição automática

```kotlin
// Antes
Text(text = "Configurações")

// Depois
Text(text = stringResource(R.string.settings_title))
```

Android Studio: **Refactor > Extract > String Resource** automatiza item por item.

### Fase 4 — Tradução

- **values/strings.xml** → pt-BR (mantém atual)
- **values-en/strings.xml** → inglês (tradução manual ou Crowdin)
- **values-es/strings.xml** → espanhol (mercado LATAM grande)

### Fase 5 — Formatação culture-aware

Substituir formatação hardcoded:

```kotlin
// Antes
"R$ ${"%.2f".format(price)}"

// Depois
java.text.NumberFormat.getCurrencyInstance(Locale.getDefault()).format(price)
```

E para datas:
```kotlin
// Antes
SimpleDateFormat("dd/MM/yyyy").format(date)

// Depois
DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
    .withLocale(Locale.getDefault())
    .format(localDate)
```

---

## Convenções para Novas Strings

### Naming

```xml
<!-- Geral: <feature>_<contexto>_<finalidade> -->
<string name="settings_api_key_title">Chaves de API</string>
<string name="settings_api_key_save">Salvar</string>
<string name="deals_filter_min_discount">Desconto mínimo</string>

<!-- Comum (em :core:ui): cm_* -->
<string name="cm_retry">Tentar novamente</string>
<string name="cm_back">Voltar</string>
<string name="cm_cancel">Cancelar</string>
```

### Plurais

```xml
<plurals name="deals_count">
    <item quantity="one">%d oferta encontrada</item>
    <item quantity="other">%d ofertas encontradas</item>
</plurals>
```

```kotlin
pluralStringResource(R.plurals.deals_count, count, count)
```

### Placeholders

```xml
<string name="game_price_format">R$ %1$.2f</string>
<string name="game_card_a11y">Capa de %1$s, preço %2$s</string>
```

```kotlin
stringResource(R.string.game_card_a11y, game.title, formattedPrice)
```

> **Sempre numerar placeholders** (`%1$s`, `%2$d`) — em outros idiomas a ordem das palavras pode mudar.

### Comentários para tradutores

```xml
<!-- Texto exibido na home quando o usuário ainda não configurou a chave da API ITAD -->
<string name="home_api_key_required">Configure sua API Key para ver os deals</string>
```

---

## Idiomas-alvo Sugeridos

| Locale | Justificativa | Prioridade |
|---|---|---|
| `pt-BR` | Idioma atual | ✅ Já existe |
| `en` | Mercado global, contribuidores GitHub | 🔴 Alta |
| `es` | LATAM (México, Argentina, Chile) — grande comunidade gamer | 🟡 Média |
| `pt-PT` | Português europeu (variantes léxicas: "rato" vs "mouse") | 🟢 Baixa |
| `de` | Mercado europeu forte de PC gaming | 🟢 Baixa |
| `ru` | Mercado grande de keyshops (Plati, Steam BR vs RU pricing) | 🟢 Baixa |

---

## Locale do App vs Locale do Sistema

Android 13+ permite definir locale por app via `LocaleManager`:

```kotlin
// Settings de futuro idioma
val localeList = LocaleListCompat.forLanguageTags("en")
AppCompatDelegate.setApplicationLocales(localeList)
```

E declarar no `AndroidManifest.xml`:
```xml
<application
    android:localeConfig="@xml/locales_config"
    ...>
```

```xml
<!-- res/xml/locales_config.xml -->
<locale-config xmlns:android="http://schemas.android.com/apk/res/android">
    <locale android:name="pt-BR" />
    <locale android:name="en" />
    <locale android:name="es" />
</locale-config>
```

Isso permite que o usuário escolha o idioma do app **independente** do sistema, em **Settings > Apps > GameHunter > Idioma**.

---

## Veja também

- [DESIGN_SYSTEM.md](./DESIGN_SYSTEM.md) — Tipografia (algumas famílias podem precisar de fallback para cirílico)
- [ACESSIBILIDADE.md](./ACESSIBILIDADE.md) — `contentDescription` precisa ser i18n também
- [../ROADMAP.md](../ROADMAP.md) — Trilha D (qualidade, i18n)
