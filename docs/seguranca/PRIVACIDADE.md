# Privacidade — GameHunter

> Política de privacidade técnica e base para o formulário **Data Safety** da Google Play Console. Em uma frase: **o app não coleta nem envia nenhum dado pessoal a servidores próprios — tudo fica no dispositivo do usuário.**

**Versão coberta:** `v1.25.17`
**Última atualização:** 23/12/2026 (revisão geral `docs/revisao/2026-12-17-geral`, apontamento `PRV-001`)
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
| **Crashes** | Stack traces | ❌ Não enviado. Fica em `files/diagnostics/crash_log.txt` (até 5 entradas); só sai do aparelho se o usuário tocar em "compartilhar" | Local (arquivo) |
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
- **Sua chave de API** (se aplicável — ITAD, RAWG, GG.deals; IGDB/Twitch usam Client-ID e token)
- **Parâmetros da consulta**: título ou ID do jogo, filtros, país/moeda e, no caso da verificação de alertas em segundo plano, **os IDs dos jogos da sua lista de alertas** (enviados à ITAD em lotes de até 200 e ao GG.deals em lotes de até 100)

### O que essas APIs **não** recebem

- Seu nome, e-mail ou conta
- ID do dispositivo, IMEI, Android ID ou ID de publicidade
- Localização (nem permissão de localização existe no app)
- A sua lista de jogos salvos como um todo é conhecida pela ITAD/GG.deals **apenas** na medida dos IDs enviados na verificação de alertas e nas consultas de preço

### Cookie enviado à loja da Steam

Ao carregar a página de um jogo, o app envia à `store.steampowered.com` o cookie `birthtime=628502401; wants_mature_content=1`, que **declara uma data de nascimento fixa (maior de idade)** para pular a verificação de idade e obter trailers e descrição de jogos com restrição. É uma declaração feita em nome do usuário, por isso existe a preferência **Configurações → "Permitir conteúdo adulto"**: ligada por padrão (decisão do responsável, D11); desligada, o cookie não é enviado. Risco aceito e documentado.

### Fontes e integrações

| Integração | Host | Oficial? | Controle do usuário |
|---|---|---|---|
| IsThereAnyDeal (preços, histórico, bundles) | `api.isthereanydeal.com` | Sim (chave própria) | Obrigatória |
| RAWG (metadados, capturas) | `api.rawg.io` | Sim (chave própria) | Opcional |
| IGDB / Twitch OAuth e Helix | `api.igdb.com`, `id.twitch.tv`, `api.twitch.tv` | Sim | Opcional; "Ao vivo no Twitch" pode ser desligado |
| Steam (jogadores, conquistas, avaliações) | `api.steampowered.com`, `store.steampowered.com` | Parcial: `appdetails`/`appreviews` e a página HTML da loja **não são APIs documentadas** | Jogadores online pode ser desligado |
| SteamCharts (pico histórico de jogadores) | `steamcharts.com` | **Não oficial** (leitura da página) | Faz parte de "Jogadores online" |
| ProtonDB (compatibilidade Linux/Deck) | `www.protondb.com` | **Não oficial** | Pode ser desligado |
| HowLongToBeat (tempo de jogo) | `howlongtobeat.com` | **Não oficial** (engenharia reversa dos chunks JS do site) | **Opt-in, desligado por padrão**, marcado como beta |
| GG.deals (preços de keyshops) | `api.gg.deals` | Sim (chave própria) | Opcional; pode ser desligado |
| OpenCritic (notas da crítica) | `api.opencritic.com` | Sim | — |
| Epic Free Games | `store-site-backend-static.ak.epicgames.com` | **Não oficial** (endpoint público da loja) | — |
| FreeToGame, GamerPower | `www.freetogame.com`, `www.gamerpower.com` | Sim (APIs públicas) | — |
| Calendário de promoções | `gist.githubusercontent.com` | JSON publicado pelo responsável do app | Cache de 24 h |
| Imagens | `images.igdb.com`, CDNs da Steam e das lojas | — | Cache local |

> **Fontes não oficiais (SteamCharts, ProtonDB, HowLongToBeat, raspagem da loja da Steam, endpoint da Epic) são risco aceito** (Q13 da revisão): podem mudar ou bloquear sem aviso, o app degrada sem elas (a seção some ou fica vazia) e nenhuma é necessária para preços e alertas.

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
| `FOREGROUND_SERVICE` e `FOREGROUND_SERVICE_DATA_SYNC` | A verificação de alertas tenta rodar em primeiro plano (sistema pode recusar; ela segue sem isso) | Opcional na prática |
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
| Room DB (`dealhunter.db`) | Jogos salvos (com preços e keyshop), alertas por jogo, histórico de buscas, histórico de preços, log de alertas enviados, cache de jogos e ofertas | ❌ (mas em sandbox privado) |
| `EncryptedSharedPreferences` (`dealhunter_api_keys`) | Chaves de API (ITAD, RAWG, GG.deals), Client-ID/secret/token IGDB | ✅ AES-256-GCM. Se o armazenamento seguro não abrir, as chaves ficam **só em memória** na sessão (nunca em texto puro) |
| DataStore `notification_config` | Horário e modo dos alertas, canais; **campos SMTP/e-mail/WhatsApp existem no código mas a funcionalidade não está ativa na interface** | ❌ |
| DataStore `user_preferences`, `price_alert_config`, `alert_run_status` | Preferências (tema, moeda, lojas desativadas, opt-ins), alerta global, status da última verificação | ❌ |
| `files/diagnostics/crash_log.txt` | Últimas falhas do app (modelo do aparelho, versão do Android e do app, stack trace) | ❌ |
| Cache de imagens (Coil) | Capas, screenshots | ❌ |

**Backup do Android (`allowBackup="true"`):** `backup_rules.xml` e `data_extraction_rules.xml` **excluem** as chaves de API, o banco Room e o DataStore. Na prática, reinstalar ou trocar de aparelho **não restaura** jogos salvos, alertas nem preferências (a revisão geral prevê exportar/importar em JSON, passo 7.9, e revisar essas exclusões).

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
| Exclusão | Desinstalar, "Limpar dados" do Android, ou remover jogos/alertas diretamente no app. "Limpar cache" apaga caches e histórico de buscas, **não** os jogos salvos, os alertas nem o log de avisos enviados |
| Portabilidade | Sem backup automático dos dados do usuário hoje; exportar/importar JSON está previsto (revisão geral, passo 7.9) |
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
