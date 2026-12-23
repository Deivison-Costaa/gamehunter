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

## Onda 3 — Alertas e notificações

- [ ] **3.3 `ARQ-002` — alerta continua funcionando (regressão da refatoração).** Salve um jogo, crie um alerta de "Preço máximo" com valor acima do preço atual e, em Configurações, toque em "Testar alertas de preço agora". Esperado: chegam a notificação de teste e a notificação do jogo com o menor preço; tocar nela abre o jogo.
- [ ] **3.4 `ASY-001`/`SOP-001` — sem "Manter app ativo".** Em Configurações → Notificações, o cartão "Manter app ativo em background" não existe mais. Abra e feche o app algumas vezes: nenhuma notificação persistente aparece e o app não fecha sozinho.
- [ ] **3.4 `ASY-001` — alerta com o app fechado (Android 12 a 15).** Deixe um alerta de preço máximo acima do preço atual de um jogo, agende o horário para daqui a ~2 minutos (Configurações → horário), feche o app (deslize para fora dos recentes) e aguarde. Esperado: a notificação do jogo chega no horário, mesmo sem nunca abrir o app depois. Faça uma vez com a otimização de bateria ligada e outra desligada e anote a diferença.
- [ ] **3.6 `ASY-003` — notificações bloqueadas.** Bloqueie as notificações do GameHunter nas configurações do Android, toque em "Testar alertas de preço agora" e depois reative as notificações e toque de novo. Esperado: na primeira vez nada é notificado; na segunda, o alerta do jogo chega (não ficou "gasto" enquanto estava bloqueado). Repita bloqueando só o canal de alertas.
- [ ] **3.7 `ASY-002` — rede ruim no horário do alerta.** Com um alerta que deveria disparar, ligue o modo avião, toque em "Testar alertas de preço agora", aguarde ~1 minuto e desligue o modo avião. Esperado: o sistema refaz a verificação sozinho em alguns minutos e a notificação chega (a espera cresce a cada tentativa, até 5).
- [ ] **3.8 `COR-004` — snapshot com todas as lojas.** Salve um jogo vendido em várias lojas, crie um alerta restrito a UMA loja (a mais cara) e toque em "Testar alertas de preço agora". Em Minha Lista, o cartão do jogo deve mostrar o melhor preço entre TODAS as lojas, não só a escolhida; a notificação (se houver) só considera a loja do alerta.
- [ ] **3.9 `COR-005` — atualização do app com migração do banco (21→22).** Instale esta versão POR CIMA da anterior (sem desinstalar), com jogos salvos e uma chave GG.deals configurada. Esperado: o app abre normalmente, Minha Lista mantém todos os jogos e preços. Depois toque em "Testar alertas de preço agora": o preço keyshop dos jogos com alerta é renovado (a lista mostra o valor atual).
- [ ] **3.9 `COR-005` — keyshop obsoleto não dispara.** Difícil de forçar sem mexer em dados; se tiver um jogo cujo preço keyshop mudou desde que foi salvo, confira que a notificação usa o preço atual do GG.deals, não o antigo.
- [ ] **3.10 `COR-007` — um aviso por ciclo.** Com um alerta ativo, deixe o aparelho passar por dois horários agendados seguidos (ex.: agenda diária, dias consecutivos). Esperado: um aviso por jogo por ciclo, mesmo que a execução de um dia tenha atrasado algumas horas; se o preço cair depois de avisado, chega um novo aviso no ciclo seguinte (ou no mesmo, ao rodar de novo).
- [ ] **3.11 `DAD-004` — jogo salvo sobrevive à poda.** Salve um jogo, abra o app só depois de mais de 7 dias (ou ajuste a data do aparelho +8 dias) sem abrir o jogo, e vá em Minha Lista → jogo. Esperado: o detalhe abre offline com descrição e imagens (o cache dele não foi podado).
- [ ] **3.10 `DAD-005` — remover jogo remove o alerta.** Crie um alerta para um jogo, remova o jogo da Minha Lista, salve-o de novo. Esperado: o alerta não volta sozinho (o jogo está sem alerta específico).
- [ ] **3.10 `DAD-005` — limpar cache não reenvia avisos.** Depois de receber um aviso, vá em Configurações → "Limpar cache" e toque em "Testar alertas de preço agora" (isso ignora o dedup de propósito); depois, no horário agendado, o mesmo aviso NÃO deve chegar de novo no mesmo ciclo.
- [ ] **3.12 `ASY-003`/D8 — reinício ao trocar a chave ITAD (sem mudança de código; decisão sua).** Com uma chave já válida, troque-a em Configurações. Esperado: aparece o aviso de reinício e, ao confirmar, o app reabre já com a chave nova. Veja o relato da investigação em `execucao.md` (passo 3.12) antes de decidir se o reinício pode sair.
- [ ] **3.13 `OBS-002` — status da verificação.** Configurações → Notificações → "Última verificação de preços": sem verificação aparece "Ainda não houve…". Toque em "Testar alertas de preço agora"; após alguns segundos o cartão mostra data/hora, "concluída", jogos verificados e alertas encontrados.
- [ ] **3.13 `OBS-002` — falha visível.** Com o modo avião ligado, toque em "Testar alertas…": o cartão deve mostrar "parcial" ou "falhou" com o motivo, e voltar a "concluída" depois de religar a rede (a nova tentativa ocorre sozinha em alguns minutos).
- [ ] **3.13 `ASY-004` — recuperação de ciclo perdido.** Defina a agenda para 2h ou mais atrás do horário atual, force a parada do app (Info do app → Forçar parada) e abra o app. Esperado: a verificação roda sozinha logo depois da abertura (o cartão atualiza a data) quando nenhuma verificação concluiu desde o horário agendado do dia; se já concluiu hoje, não roda.
- [ ] **3.13 `ASY-004` — reinício do aparelho.** Reinicie o aparelho com o ciclo do dia ainda sem verificação e mais de 2h depois do horário: após o boot a verificação deve rodar sozinha.

## Onda 4 — Chaves de API e segurança

- [ ] **4.1 `SEG-001` — debug e release lado a lado.** Instale o APK debug (`./gradlew installDebug`) e o release no mesmo aparelho. Esperado: dois apps ("GameHunter" duas vezes), com dados independentes; o debug precisa das chaves de API configuradas de novo (é outro app). Atenção: o app que você usa no dia a dia deve ser o **release** assinado com a sua chave; instalar o release por cima do APK debug antigo (mesmo package, outra assinatura) exige desinstalar o antigo antes, o que apaga os dados dele (exporte antes, se importar).
- [ ] **4.1 `SEG-001` — chave de release.** Se algum dia o `.jks` de release tiver sido compartilhado ou copiado para outras máquinas, avalie rotacionar (D4: você decidiu "só eu", sem rotação). Nada a fazer agora.
