# Changelog — GameHunter

> Todas as mudanças relevantes neste sistema são documentadas aqui.  
> O formato segue [Keep a Changelog](https://keepachangelog.com/pt-BR/1.0.0/) e o versionamento segue [Semantic Versioning](https://semver.org/lang/pt-BR/).

---

## Tipos de mudança

- **Adicionado** — Novas funcionalidades
- **Alterado** — Mudanças em funcionalidades existentes
- **Corrigido** — Correções de bugs

---

## [Unreleased]

### Adicionado
- Exibição de DLCs e Edições/Pacotes Steam na tela de detalhe do jogo
- Imagens de DLCs e pacotes via CDN do ITAD (`assets.isthereanydeal.com/{uuid}/banner300.jpg`)
- Preço, desconto e tags HOT/ATL nos cards de DLC e pacote
- Créditos do IsThereAnyDeal na interface

### Corrigido
- Tags HOT/ATL em DLCs e pacotes agora usam a mesma lógica da tela Home/Deals/Lista (baseada em `flag` da API, não apenas no percentual de desconto)
- Pacotes Steam agora referenciam o UUID correto do ITAD (via `POST lookup/id/shop/61/v1` com `"sub/{id}"`)
- `getOverview` corrigido para desserializar resposta como objeto wrapper `{"prices":[...]}` e não como lista

---

## [v1.0.0] — 2026-04-17

> Versão inicial com todas as funcionalidades core implementadas.

### Adicionado
- **Tela Home:** trending deals, jogos populares, seções de descoberta
- **Tela Search:** busca por título com histórico persistido (Room)
- **Tela Deals:** feed paginado de ofertas com filtros (lojas, desconto mínimo, país)
- **Tela de Detalhe do Jogo:**
  - Preços por loja com desconto, flags HOT/ATL, vouchers
  - All-time low com comparação visual
  - Gráfico de histórico de preços (Vico)
  - Bundles ativos (Humble, Fanatical, etc.)
  - Serviços de assinatura (Game Pass, EA Play, etc.)
  - Screenshots em carrossel horizontal
  - Trailers via IGDB/YouTube (ExoPlayer)
  - Score de crítica (OpenCritic) com tier visual
  - Botão de salvar na lista pessoal
  - Navegação para DLCs e edições (telas individuais)
- **Minha Lista:** jogos salvos com snapshot de preço offline, notas pessoais, tags
- **Wishlist:** lista de desejos com alertas de preço configuráveis
- **Jogos Gratuitos:** agregação de Epic Free Games + FreeToGame + GamerPower
- **Coleção:** coleção pessoal do usuário
- **Lojas:** listagem das lojas disponíveis via ITAD
- **Configurações:**
  - Gerenciamento de API keys (ITAD obrigatória, RAWG/IGDB/Steam opcionais)
  - Configuração de alertas de preço (push, email, WhatsApp)
  - Intervalo e horário de verificação de preços
  - Preferências de moeda e país
- **Alertas de preço em background:**
  - AlarmManager com `setExactAndAllowWhileIdle` para alarmes precisos
  - PriceAlertWorker (WorkManager) verificando batch de até 200 jogos
  - Suporte a push, email (SMTP via JavaMail) e WhatsApp
  - Janela de dedup de 22h para evitar spam
  - BootReceiver para reagendar alarmes após reinicialização
- **Sistema de criptografia:** API keys armazenadas com AES-256-GCM (EncryptedSharedPreferences)
- **Paginação:** Paging 3 com `DealsPagingSource`, `PopularDealsPagingSource`, `GameSearchPagingSource`
- **Modo offline:** dados cacheados em Room, visíveis sem internet
- **Tags de deals:** HOT (flag "N" = novo mínimo histórico) e ATL (flag "H" = mínimo histórico)
- **Ordenação da lista:** por desconto, preço, título ou data de salvamento
- **Modos de visualização:** lista (linhas) ou blocos (grid) na aba Lista
- **Estado persistido:** modo de visualização salvo em DataStore

### Alterado
- Lojas sem relevância removidas do feed de deals
- Barra de progresso de desconto ajustada visualmente

### Corrigido
- Erros de loading de preços na lista de jogos
- Problema de navegação na BottomBar ao retornar de telas profundas
- Memory leaks identificados pelo LeakCanary
- Notificações de background causando reinicializações desnecessárias
- Horário e periodicidade de notificações respeitando timezone do dispositivo
