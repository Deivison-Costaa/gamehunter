# Testes manuais pendentes — revisão geral 2026-12-17

Tudo o que não pude verificar sem aparelho, emulador ou acesso ao GitHub. Marque cada item ao testar.
Cada item cita o passo do plano e o apontamento. O que falhar vira ocorrência no `execucao.md`.

**Preparação sugerida:** um aparelho com a versão anterior instalada (v1.25.14) e dados (Minha Lista com alguns jogos e um alerta), e um emulador Android 8 ou 9 e outro Android 15 para os itens marcados.

## Onda 1 — Rede de segurança e app que não abre

- [ ] **1.5 `DAD-001` — atualizar sobre banco antigo.** Instale uma versão antiga com banco v1 ou v2 (se não tiver, pule: o teste automático já cobre) e atualize por cima. Esperado: o app abre e mantém a Minha Lista.
- [ ] **1.5 `DAD-001` — atualizar sobre a v1.25.14.** Com a Minha Lista cheia, instale a nova versão por cima. Esperado: abre sem travar e nada se perde.
- [ ] **1.7 `SEG-002` — chave com espaço.** Em Configurações, cole uma chave ITAD com espaço ou quebra de linha no fim e toque em Testar. Esperado: aceita.
- [ ] **1.7 `SEG-002` — credencial IGDB inválida.** Cole um Client ID ou token com letra acentuada e salve. Esperado: o card mostra "inválida" e o app não fecha.
- [ ] **1.8 `CNF-004` — detalhe sem rede.** Com o modo avião, abra um jogo que nunca abriu. Esperado: tela de erro, sem o app fechar.
- [ ] **1.2 `DVO-001` — CI.** Depois de você dar push na branch, confira no GitHub que o workflow rodou e passou.
- [ ] **1.3 `DVO-001` — proteção da `master` (manual, sem código).** Configure a regra exigindo o check "Build & Unit Tests".

## Onda 2 — O que o usuário vê errado hoje

- [ ] **2.1 `FRT-001` — Configurar agora.** Sem chave ITAD (apague em Configurações), abra a aba Deals e toque em "Configurar agora". Esperado: abre a tela de Configurações.
- [ ] **2.2 `FRT-004` — erro sem rede.** Com o modo avião e sem cache, abra Home, Deals, Minha Lista (com a lista vazia no cache) e Jogos Grátis. Esperado: "Sem conexão com a internet. Verifique a rede e tente de novo.", nunca "Unable to resolve host".
- [ ] **2.2 `FRT-004` — chave recusada.** Salve uma chave ITAD inválida (qualquer texto) e abra a aba Deals ou a Home. Esperado: "A chave de API foi recusada. Revise-a em Configurações." (sem "HTTP 401").
- [ ] **2.3 `CNF-001` — detalhe sem cache e sem rede.** Com o modo avião, abra um jogo que nunca foi aberto. Esperado: mensagem de erro com o botão "Tentar novamente"; ao religar a rede e tocar no botão, o jogo carrega.
- [ ] **2.3 `CNF-001` — detalhe com cache.** Abra um jogo já visitado com a rede desligada. Esperado: continua abrindo com os dados salvos.
- [ ] **2.5 `COR-001` — keyshop em dólar.** Com a chave da GG.deals configurada e a opção keyshop ligada, abra a aba Deals e a Home (Em alta) e procure jogos cuja loja seja "Keyshop". Esperado: nenhum card mostra preço em dólar convertido como se fosse reais; o preço do card Keyshop é sempre menor que o da loja oficial em reais.
- [ ] **2.6 `COR-009` — filtro por loja.** Na aba Deals, filtre por uma loja (ex.: Steam). Esperado: os jogos em que a Steam é a mais barata continuam aparecendo, mesmo quando outra loja lista o jogo em dólar.
- [ ] **2.7 `COR-008` — Em alta com filtro restritivo.** Na aba Deals, ordene por popularidade ("trending"), escolha uma loja menos comum (ex.: GOG) ou desconto mínimo alto e role até o fim. Esperado: a lista continua carregando mais jogos em vez de parar vazia na primeira tela; se realmente não houver oferta, termina com "nenhuma oferta".
- [ ] **2.7 `COR-008` — Home, seção Populares.** Na Home, toque em "carregar mais" na seção Populares várias vezes. Esperado: jogos novos aparecem a cada toque, sem lacunas evidentes no ranking (a primeira carga agora pode trazer mais de 10 jogos).
- [ ] **2.8 `COR-010` — filtro de lojas.** Em Configurações → Lojas e Plataformas, desative "EA App / Origin" e depois "Battle.net". Esperado: ofertas EA/Origin e Battle.net somem das abas Deals/Home/detalhe, mas jogos vendidos por outras lojas (ex.: Beamdog, Battlestate) continuam aparecendo. Reative as lojas ao terminar.
- [ ] **2.9 `COR-006` — datas das ofertas (Android 8 a 13).** Só em aparelho ou emulador com Android 8 a 13: abra o detalhe de um jogo com bundle ou assinatura (Game Pass/Humble) e a aba Deals. Esperado: aparecem as datas de expiração/saída e a ordenação "mais recentes" funciona (antes, ofertas com horário em deslocamento "+02:00" ficavam sem data). Em Android 14+ não há mudança visível.
- [ ] **2.10 `DAD-002` — rolagem longa sem travar.** Na aba Deals, role a lista até o fim várias vezes (ordenação padrão e também "maior desconto"). Esperado: nenhum fechamento do app e nenhum jogo repetido seguido na lista.
- [ ] **2.11 `COR-002` — slider do alerta.** Em Minha Lista (ou Wishlist), abra o alerta de um jogo sem alerta prévio. Esperado: o tipo "Percentual" abre com "Desconto mínimo: 50%"; o slider vai de 5% a 100%. Salve e reabra: mostra o valor salvo.
- [ ] **2.11 `COR-002` — alerta antigo com 0%.** Se existir um alerta antigo de percentual com 0%, ao reabri-lo o slider mostra 5% e ele não dispara notificação por qualquer desconto.
- [ ] **2.12 `COR-003` — preço máximo com vírgula.** No alerta de um jogo, escolha "Preço máximo" e digite `49,90`. Esperado: o campo aceita a vírgula, salva e, ao reabrir, mostra `49,90`. Digite `4.9.9` ou `0`: o campo fica vermelho com "Informe um valor maior que zero, por exemplo 49,90" e o Salvar não grava.
- [ ] **2.13 `COR-012` — jogo grátis dispara alerta.** Só observável quando um jogo com alerta de "Preço máximo" ficar grátis (ex.: resgate temporário na Steam/Epic): esperado receber a notificação. Não há como forçar isso; se não ocorrer durante os testes, marque como "não observado".
