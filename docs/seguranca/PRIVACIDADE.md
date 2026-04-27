# Privacidade — GameHunter

> Política de privacidade técnica e base para o formulário **Data Safety** da Google Play Console. Em uma frase: **o app não coleta nem envia nenhum dado pessoal a servidores próprios — tudo fica no dispositivo do usuário.**

**Versão coberta:** `v1.8.0`
**Última atualização:** 27/04/2026
**Responsável:** Deivison Costa

---

## Sumário

- [Política em Linguagem Simples](#política-em-linguagem-simples)
- [Dados Coletados](#dados-coletados)
- [Dados Compartilhados com Terceiros](#dados-compartilhados-com-terceiros)
- [Permissões e Por Quê](#permissões-e-por-quê)
- [Armazenamento Local](#armazenamento-local)
- [Direitos do Usuário](#direitos-do-usuário)
- [Para a Play Store — Data Safety Form](#para-a-play-store--data-safety-form)
- [Crianças (COPPA / GDPR-K)](#crianças-coppa--gdpr-k)

---

## Política em Linguagem Simples

> **O GameHunter não tem servidor próprio.** Tudo que você faz no app (jogos salvos, alertas, histórico de buscas, chaves de API) fica armazenado apenas no seu dispositivo, criptografado quando aplicável.
>
> O app consulta diretamente APIs de terceiros (IsThereAnyDeal, Steam, Epic, etc.) **a partir do seu dispositivo** para buscar preços e informações de jogos. Essas APIs podem ver seu IP e padrões de uso, mas **não recebem nenhum identificador pessoal do GameHunter**.
>
> Você pode desinstalar o app a qualquer momento e todos os seus dados são apagados.

---

## Dados Coletados

| Categoria | Dado | Coletado? | Onde fica? |
|---|---|---|---|
| **Identificadores pessoais** | Nome, e-mail | ❌ Não | — |
| **Identificadores técnicos** | Android ID, IDFA, IMEI | ❌ Não | — |
| **Localização** | GPS, IP geográfico | ❌ Não (app não pede permissão de localização) | — |
| **Contatos** | Lista de contatos | ❌ Não | — |
| **Conta** | Login social, OAuth | ❌ Não (app não tem contas) | — |
| **Atividade no app** | Telas visitadas, cliques | ❌ Não enviado a lugar nenhum | — |
| **Crashes** | Stack traces | ❌ Não enviado (Crashlytics está em deps mas não é usado em runtime) | — |
| **Chaves de API** | ITAD/Steam/RAWG/etc. | ✅ Inseridas pelo usuário | Local (`EncryptedSharedPreferences`, AES-256) |
| **Lista de jogos salvos** | Títulos, snapshots de preço | ✅ Salvas pelo usuário | Local (Room DB) |
| **Wishlist** | Jogos com alerta | ✅ Salvas pelo usuário | Local (Room DB) |
| **Histórico de buscas** | Queries digitadas | ✅ Para autocompletar | Local (Room DB) |
| **Configurações** | Modo de notificação, horário, locale | ✅ | Local (DataStore) |
| **E-mail SMTP (opcional)** | Endereço para enviar alertas | ⚠️ Apenas se o usuário ativar | Local (DataStore criptografada) |

---

## Dados Compartilhados com Terceiros

> **Nenhum dado é "compartilhado" no sentido formal** (vendido ou enviado para fins comerciais). O que existe é **acesso direto às APIs**, originário do dispositivo do usuário.

### O que essas APIs veem

Quando você usa o app, as APIs externas recebem requisições HTTPS contendo:

- **Seu IP público** (mesmo IP que qualquer site visitado mostra)
- **User-Agent do OkHttp** (genérico, não identifica o app individualmente)
- **Sua chave de API** (se aplicável — ITAD, RAWG, GG.deals, etc.)
- **Parâmetros da consulta** (título do jogo buscado, filtros, etc.)

### O que essas APIs **não** recebem

- Seu nome, e-mail ou conta
- ID do dispositivo
- Localização precisa
- Outras coisas que você fez no app

### Lista de APIs e seus termos

| API | Política de privacidade |
|---|---|
| IsThereAnyDeal | https://isthereanydeal.com/privacy/ |
| RAWG | https://rawg.io/privacy_policy |
| IGDB / Twitch | https://www.twitch.tv/p/legal/privacy-notice/ |
| Steam | https://store.steampowered.com/privacy_agreement/ |
| GG.deals | https://gg.deals/privacy/ |
| OpenCritic | https://opencritic.com/privacy |
| Epic Games | https://www.epicgames.com/site/en-US/privacypolicy |
| FreeToGame | https://www.freetogame.com/privacy-policy |
| GamerPower | https://www.gamerpower.com/privacy-policy |

> Recomendamos ler os termos das APIs cuja chave você cadastrar.

---

## Permissões e Por Quê

| Permissão | Para quê | Crítica? |
|---|---|---|
| `INTERNET` | Consultar APIs de preço | ✅ Essencial |
| `ACCESS_NETWORK_STATE` | Detectar offline para mostrar cache | ✅ Essencial |
| `POST_NOTIFICATIONS` (Android 13+) | Alertas de queda de preço | Opcional — usuário pode negar |
| `VIBRATE` | Vibração nas notificações | Opcional |
| `FOREGROUND_SERVICE` | Serviço para manter alertas confiáveis | Necessário p/ alertas em background |
| `RECEIVE_BOOT_COMPLETED` | Reagendar alarmes após reiniciar o celular | Necessário p/ alertas |
| `SCHEDULE_EXACT_ALARM` (Android 12+) | Disparar alertas no horário exato | Necessário p/ alertas pontuais |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Pedir exceção para alertas chegarem em standby | Opcional — usuário pode negar |
| `READ_EXTERNAL_STORAGE` (apenas Android ≤ 12) | Backup de capas baixadas (legado) | Opcional |
| `WRITE_EXTERNAL_STORAGE` (apenas Android ≤ 9) | Idem (legado) | Opcional |

> Permissões "perigosas" como `LOCATION`, `CAMERA`, `MICROPHONE`, `READ_CONTACTS`, `READ_PHONE_STATE` **não são solicitadas**.

---

## Armazenamento Local

Todo armazenamento é no diretório privado do app, inacessível por outros apps sem root:

| Tipo | Conteúdo | Criptografado? |
|---|---|---|
| Room DB (`dealhunter.db`) | Jogos salvos, wishlist, alertas, histórico, log de alertas | ❌ (mas em sandbox privado) |
| `EncryptedSharedPreferences` (`dealhunter_api_keys`) | Chaves de API, credenciais SMTP | ✅ AES-256-GCM |
| DataStore (`*.preferences_pb`) | Preferências (modo de notificação, locale, sort, etc.) | ❌ |
| Cache de imagens (Coil) | Capas, screenshots | ❌ |
| Cache de OkHttp | Respostas HTTP recentes | ❌ |

**Limpar dados:**
- **Settings > Apps > GameHunter > Storage > Clear Data** apaga tudo
- Desinstalar o app remove todos os dados associados

---

## Direitos do Usuário

> Como o GameHunter não envia dados a servidores próprios, **não há "conta a deletar"** nem "dados a exportar de servidor". Tudo o que existe está no seu dispositivo, sob seu controle exclusivo.

| Direito (LGPD/GDPR) | Como exercer |
|---|---|
| Acesso aos dados | Os dados estão no app — em telas como My List, Wishlist, Settings |
| Correção | Editar/remover qualquer entrada diretamente no app |
| Exclusão | Desinstalar o app ou usar "Limpar Cache" em Settings |
| Portabilidade | (futuro) Backup automático Android + roadmap de export JSON |
| Revogação de consentimento | Revogar permissões em Settings do Android |
| Não-discriminação | App funciona igual com ou sem chaves opcionais (ITAD permanece obrigatória apenas porque sem ela não há catálogo) |

---

## Para a Play Store — Data Safety Form

Quando submeter o app à Play Console, preencher a seção **Data Safety** com:

### "Does your app collect or share any of the required user data types?"
**Resposta:** No

### "Is all of the user data collected by your app encrypted in transit?"
**Resposta:** Yes (HTTPS para todas as APIs)

### "Do you provide a way for users to request that their data be deleted?"
**Resposta:** Yes (uninstall + clear data, conforme política Android)

### Justificativa
"GameHunter does not collect, transmit, or share any user data with the developer or any third party. All data (game lists, wishlists, search history, API keys, alert configurations) is stored exclusively on the user's device. The app communicates directly with public game-related APIs (IsThereAnyDeal, Steam, Epic Games, etc.) on behalf of the user; these third-party services receive only the user's IP address and the user-provided API key (if applicable), as part of normal HTTPS requests originated from the device."

---

## Crianças (COPPA / GDPR-K)

- **Faixa etária alvo:** 13+ (público gamer geral; não há conteúdo adulto explícito mas há catálogo de jogos sem filtro de classificação)
- O app **não coleta dados de menores** porque **não coleta dados de ninguém**
- Não exibe anúncios
- Não permite chat / interação social

> Para evitar enquadramento como "directed to children" na Play Store, seguir guideline de **Designed for Families** apenas se quiser ampliar audiência (não é o caso atualmente).

---

## Contato

Dúvidas sobre privacidade, abrir uma issue em:
- Repositório: (definir URL pública oficial)
- E-mail (se tornar público): (definir)

---

## Veja também

- [SEGURANCA.md](./SEGURANCA.md) — Controles técnicos (criptografia, ProGuard, comunicação)
- [../api/AUTENTICACAO.md](../api/AUTENTICACAO.md) — Como as chaves são armazenadas
- [../FEATURES.md](../FEATURES.md) — O que o app realmente faz com seus dados (resposta: nada além de uso local)
