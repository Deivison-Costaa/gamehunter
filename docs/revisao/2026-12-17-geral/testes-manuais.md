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
