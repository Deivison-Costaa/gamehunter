# Relatório de mudanças — GameHunter (revisão geral)

- **Status:** Concluído parcialmente: Ondas 1 a 8 executadas; ficaram **parciais** a Onda 5 (passos 5.9–5.11 adiados) e itens com desvio (ver §5); os passos 1.3 e 8.9 são manuais, do usuário
- **Data:** 2026-12-23
- **Branch:** `revisao/2026-12-17-geral` (a partir de `fix/crashes`) · **Base:** `e959680` · **Último commit antes deste relatório:** `7f686ae`
- **Origem:** `relatorio.md` aprovado e `plano.md` ("Ondas 1 a 3", depois estendido pelo usuário às demais) em 2026-12-23
- **Skill:** revisao-sistema

## 1. Resumo

A revisão tirou o app de um estado em que 22 dos 101 testes falhavam, o CI não rodava na branch de trabalho e o alerta de preço — a função principal do app — perdia avisos em silêncio e disparava avisos falsos. Foram corrigidos: as regras de preço duplicadas (desconto, melhor oferta, keyshop, grátis), o worker de alertas (reescrito em torno de um `PriceAlertRunner` testável, com deduplicação por ciclo, status visível e catch-up), a segurança das chaves de API e do build (debug e release separados), a acessibilidade e o contraste, e a limpeza de código, tabelas e dependências sem uso. O app ganhou backup em JSON, diagnóstico mais completo e a versão passou de 1.25.14 para **1.25.22** (um bump por onda). O banco foi de v21 para **v23** (duas migrações, sem volta). O que exige atenção no deploy está no fim desta seção; o que não foi feito está na §5.

| Severidade | No plano | Corrigidos | Parciais | Adiados | Manual (usuário) |
| --- | --- | --- | --- | --- | --- |
| Crítica | 0 | 0 | 0 | 0 | 0 |
| Alta | 16 | 13 | 3 | 0 | 0 |
| Média | 43 | 32 | 6 | 4 | 1 |
| Baixa | 31 | 26 | 1 | 4 | 0 |
| **Total** | **90** | **71** | **10** | **8** | **1** |

- **Commits:** 99 (de `e959680` a `7f686ae`) · **Arquivos alterados:** 256 · **Linhas:** +11385 / −3679
- **Testes:** linha de base com 101 testes e **22 falhas**; ao fim, **366 testes, 0 falhas, 0 ignorados**, build, detekt e ktlint limpos e `assembleRelease` (R8) compilando. 265 testes a mais que a linha de base (e a suíte passou a rodar inteira), vários que **falhavam antes** da correção (marcados em `execucao.md`). Testes existentes alterados: 4 (todos explicados em `execucao.md`, "Testes existentes alterados", mais o construtor de `GameRepositoryImplTest` sem `dealDao` no 8.1); nenhum teste foi desabilitado ou teve asserção relaxada.
- **Fluxos críticos:** verificados automaticamente na JVM (alertas, preços, migrações, backup, paginação); **tudo que depende de tela, aparelho ou GitHub está no roteiro manual** (`testes-manuais.md`, uma seção por onda). Não houve aparelho nem emulador nesta execução.

**Atenção no deploy:**
- **Instale o release assinado com a sua keystore.** O debug agora é outro app (`com.dealhunter.app.debug`); quem tem um debug antigo no mesmo package precisa desinstalá-lo antes (4.1).
- **Migrações do Room 21→22 e 22→23, sem downgrade.** Atualizar **por cima**, sem desinstalar; faça um backup (Configurações → Backup) antes de testar. A 22→23 apaga as tabelas `deals`, `wishlist`, `search_history` e `price_history`, que estavam sem uso.
- **Chaves de API:** se o arquivo de chaves estiver corrompido de verdade, o app o apaga e avisa na tela (antes caía em texto puro). Campo novo "Client Secret" do IGDB (6.10). A senha SMTP antiga em texto puro é apagada no primeiro start.
- **Passos manuais:** proteção da `master` (1.3), PR/merge/tags (8.9), `git push` e conferência do CI no GitHub; **decisão pendente do 3.12** (reinício do app ao trocar a chave ITAD).
- Efeitos visíveis a conhecer: o percentual de desconto passa a truncar em todas as telas (5.3); "Populares" pode trazer mais de 10 jogos na primeira carga (2.7); vídeos da descrição começam parados com play (6.1); o app é só escuro (7.2).

## 2. Mudanças por commit

| Commit | Mensagem | Apontamentos | Arquivos | Impacto no sistema |
| --- | --- | --- | --- | --- |
| `80d00c6` | fix(data): substitui android.util.LruCache por LRU em Kotlin puro | TST-001 | 5 (+135/−3) | Passo 1.1: Testes que falhavam por dependência do Android |
| `6046c31` | ci: executa o CI em todas as branches e em todo pull request | DVO-001 | 1 (+1/−2) | Passo 1.2 / 1.3: CI em todas as branches e PRs |
| `c67b4cc` | test(data): cobre a cadeia de migrações do Room 9 a 21 na JVM | TST-003 | 4 (+182/−12) | Passo 1.4: Teste da cadeia de migrações do Room |
| `3a8d5d0` | fix(data): completa a migração 2→3 com as colunas de alert_log | DAD-001 | 2 (+38/−1) | Passo 1.5: Migração 2→3 incompleta no `alert_log` |
| `552024b` | fix(data): protege o app de DataStore corrompido e de ViewMode inválido | CNF-002 | 9 (+134/−6) | Passo 1.6: Preferências corrompidas travavam o app |
| `b2a52d6` | fix(network): normaliza credenciais e protege o header do IGDB | SEG-002 | 8 (+236/−11) | Passo 1.7: Chave de API colada com espaço ou quebra de linha |
| `c9202f3` | fix(game-detail): impede que exceção de getGame derrube o app | CNF-004 | 3 (+100/−2) | Passo 1.8: Exceção em `getGame` derrubava a tela |
| `103d6f8` | chore(release): bump versão para 1.25.15 | — | 2 (+3/−3) | Passo Bump da Onda 1: Bump 1.25.15 (versionCode 40) |
| `612593e` | docs: atualizar documentação para v1.25.15 | — | 1 (+15/−0) | Passo Bump da Onda 1: Bump 1.25.15 (versionCode 40) |
| `8d8e9a7` | docs(revisao): registrar a execução da onda 1 | TST-001, DVO-001, TST-003, DAD-001, CNF-002, SEG-002, CNF-004 | 1 (+69/−0) | Registro dos testes manuais da revisão |
| `456629a` | fix(deals): liga o botão Configurar agora à tela de configurações | FRT-001 | 3 (+4/−2) | Passo 2.1: "Configurar agora" não fazia nada |
| `77342c8` | docs(revisao): registrar testes manuais | — | 1 (+20/−0) | Registro dos testes manuais da revisão |
| `421d76c` | fix(ui): mostra mensagens de erro em português em vez do texto técnico | FRT-004 | 8 (+110/−7) | Passo 2.2: Mensagens de erro técnicas na tela |
| `73c425b` | fix(data): propaga a falha de getGame quando não há cache | CNF-001 | 3 (+86/−1) | Passo 2.3: Detalhe sem cache e sem rede ficava vazio |
| `5f880d4` | test(data): caracteriza o feed de Deals com serviços falsos | TST-004 | 1 (+214/−0) | Passo 2.4: Rede de proteção do feed de Deals |
| `bfe87be` | fix(data): ignora preço keyshop em moeda diferente da oferta | COR-001 | 4 (+149/−2) | Passo 2.5: Keyshop de outra moeda vencia a comparação |
| `6ed3607` | fix(data): compara lojas só na mesma moeda e com cupom no filtro por loja | COR-009 | 2 (+32/−2) | Passo 2.6: Comparação de lojas misturava moedas |
| `127f9b4` | fix(data): não encerra o feed Em alta no primeiro lote sem deals | COR-008 | 4 (+109/−12) | Passo 2.7: Feed Popular encerrava cedo |
| `6279cb8` | fix(data): casa lojas e DRMs por palavra inteira no filtro de lojas | COR-010 | 2 (+118/−20) | Passo 2.8: Loja identificada por substring |
| `7c3bc91` | refactor(network): unifica o parse de datas ISO-8601 em uma função | COR-006 | 6 (+87/−50) | Passo 2.9: Data de lançamento lida de dois jeitos |
| `8ce85fe` | fix(data): evita jogo duplicado na mesma lista de ofertas | DAD-002 | 4 (+50/−2) | Passo 2.10: Jogos repetidos na lista de Deals |
| `5fe6176` | fix(alerts): alerta de percentual com limite zero não dispara mais | COR-002 | 4 (+83/−4) | Passo 2.11: Alerta com limite de desconto abaixo de 1% |
| `125bdde` | fix(alerts): aceita vírgula e valida o preço máximo do alerta | COR-003 | 3 (+98/−3) | Passo 2.12: Vírgula descartada no preço-alvo |
| `471acd3` | fix(alerts): preço máximo dispara quando o jogo fica grátis | COR-012 | 2 (+17/−1) | Passo 2.13: Alerta de preço máximo e jogo grátis |
| `6c8eea1` | chore(release): bump versão para 1.25.16 | — | 2 (+3/−3) | Passo Bump da Onda 2: Bump 1.25.16 (versionCode 41) |
| `5ad4575` | docs: atualizar documentação para v1.25.16 | — | 3 (+57/−3) | Passo Bump da Onda 2: Bump 1.25.16 (versionCode 41) |
| `d172fa0` | refactor(data): injeta Clock em vez de ler a hora do sistema | TST-006 | 5 (+36/−7) | Passo 3.1: Hora injetável no use case |
| `353ba03` | refactor(notifications): extrai a verificação de alertas para o PriceAlertRunner | ARQ-002, TST-002 | 7 (+661/−324) | Passo 3.3: Lógica de alertas fora do Worker |
| `5447e4d` | fix(notifications): remove o serviço de monitoramento e torna o foreground opcional | ASY-001, SOP-001 | 8 (+11/−198) | Passo 3.4: Serviço de monitoramento duplicado |
| `35d5898` | feat(domain): adiciona suspendRunCatching e usa no PriceAlertRunner | CNF-003 | 4 (+73/−6) | Passo 3.5: `runCatching` engolia cancelamento no runner |
| `82c0024` | fix(notifications): grava o log de alertas antes de notificar | ASY-003 | 4 (+101/−24) | Passo 3.6: Alerta perdido se a notificação falhasse |
| `a881ed3` | fix(notifications): refaz a verificação quando um lote de preços falha | ASY-002 | 3 (+109/−13) | Passo 3.7: Lote com falha era ignorado em silêncio |
| `673f0b3` | fix(notifications): guarda o preço de todas as lojas no snapshot da lista | COR-004 | 2 (+68/−48) | Passo 3.8: Filtro de lojas mutilava o snapshot |
| `cd8f8c6` | fix(notifications): atualiza o preço keyshop antes de comparar com o alerta | COR-005 | 10 (+995/−6) | Passo 3.9: Preço keyshop vencido nos alertas |
| `500449b` | fix(notifications): deduplica alertas por ciclo agendado e renotifica queda | COR-007 | 6 (+184/−16) | Passo 3.10 / 3.11: Dedup por ciclo e limpeza do `alert_log` |
| `803c3f8` | fix(data): preserva alertas e log de envio e não poda jogos salvos do cache | DAD-004, DAD-005 | 7 (+185/−7) | Passo 3.10 / 3.11: Dedup por ciclo e limpeza do `alert_log` |
| `d5753fa` | feat(notifications): mostra o status da verificação e recupera ciclo perdido | OBS-002, ASY-004 | 14 (+475/−5) | Passo 3.13: Status da verificação e catch-up |
| `3ed6029` | chore(release): bump versão para 1.25.17 | — | 2 (+3/−3) | Passo Bump da Onda 3: Bump 1.25.17 (versionCode 42) |
| `c51e13e` | docs: atualizar documentação para v1.25.17 | — | 6 (+69/−5) | Passo Bump da Onda 3: Bump 1.25.17 (versionCode 42) |
| `1c528c1` | build(app): assina o debug com a chave debug e usa o sufixo .debug | SEG-001 | 4 (+18/−11) | Passo 4.1: Debug e release no mesmo package |
| `7a26a1f` | fix(settings): testa a chave de API sem sobrescrever a chave salva | SEG-003 | 17 (+311/−70) | Passo 4.2: Testar chave gravava a chave |
| `8831cf2` | fix(data): só apaga as chaves de API em corrupção real e remove o texto puro | SEG-004 | 8 (+335/−14) | Passo 4.3: Recuperação das chaves caía em texto puro |
| `f3666ca` | fix(settings): bloqueia captura de tela e sugestões nos campos de chave | SEG-008 | 3 (+36/−3) | Passo 4.4: Campos de chave |
| `30bc41e` | fix(ui): abre só links http e https vindos de APIs externas | SEG-005 | 5 (+65/−9) | Passo 4.5: Links externos |
| `aa17a3d` | fix(notifications): restringe os intents de notificação e atalhos ao próprio app | SEG-006 | 3 (+15/−3) | Passo 4.6: Atalhos estáticos |
| `414ab7a` | fix(diagnostics): restringe o FileProvider e preserva o crash mais recente | SEG-007, CNF-005 | 3 (+111/−14) | Passo 4.7: Log de crash perdia o mais recente |
| `41b91b6` | feat(settings): adiciona a opção Permitir conteúdo adulto, ligada por padrão | PRV-002 | 9 (+195/−11) | Passo 4.8: Conteúdo adulto da Steam |
| `3140606` | ci: restringe permissões, fixa ações por SHA e adiciona varredura de segredos | DVO-003 | 2 (+31/−10) | Passo 4.9: Workflow do CI |
| `a0125e8` | docs: reescreve privacidade e segurança a partir do código | PRV-001 | 3 (+70/−27) | Passo 4.10: Política de privacidade |
| `cbc5dce` | chore(release): bump versão para 1.25.18 | — | 2 (+3/−3) | Passo Bump da Onda 4: Bump 1.25.18 (versionCode 43) |
| `30c0777` | docs: atualizar documentação para v1.25.18 | — | 3 (+38/−1) | Passo Bump da Onda 4: Bump 1.25.18 (versionCode 43) |
| `3ee5e9b` | refactor(domain): move a melhor oferta para core:domain com testes de caracterização | TST-004, QLD-001 | 5 (+134/−3) | Passo 5.1 / 5.2: Golden master da melhor oferta |
| `d7d7101` | fix(domain): usa uma única regra de desconto em todo o app | COR-011 | 11 (+78/−11) | Passo 5.3: Percentual de desconto unificado |
| `a8177ee` | refactor(domain): centraliza keyshop, selos e flags de preço no domínio | QLD-001, QLD-002, QLD-008 | 15 (+225/−127) | Passo 5.4 / 5.5 / 5.8: Duplicações do pipeline de deals |
| `67780f6` | fix(domain): só chama de grátis a oferta com preço zero e desconto de 100% | DAD-003 | 5 (+23/−3) | Passo 5.7: "Grátis" por dado ausente |
| `e9ca9b2` | refactor(network): usa um único mapeador de oferta ITAD para Price | QLD-009 | 3 (+75/−41) | Passo 5.6: `getGamePrices` e voucher em branco |
| `fa2c972` | chore(release): bump versão para 1.25.19 | — | 2 (+3/−3) | Passo Bump da Onda 5: Bump 1.25.19 (versionCode 44) |
| `d008a0b` | docs: atualizar documentação para v1.25.19 | — | 3 (+28/−1) | Passo Bump da Onda 5: Bump 1.25.19 (versionCode 44) |
| `fde54f8` | fix(network): limita a espera do 429 a um orçamento de 8 segundos | RED-001 | 2 (+160/−38) | Passo 6.7: Retry de HTTP 429 |
| `19f6eba` | fix(network): limita a descoberta do endpoint HLTB e não cacheia o fallback | RED-003, CNC-001 | 4 (+196/−20) | Passo 6.9: Descoberta do endpoint do HLTB |
| `674de5f` | fix(network): requisições simultâneas esperam a renovação do token IGDB | CNC-002 | 2 (+112/−21) | Passo 6.10: Token IGDB concorrente |
| `4570926` | feat(settings): gera e renova o token IGDB a partir do Client Secret | CNC-002, DOC-001 | 7 (+227/−100) | Passo 6.10: Token IGDB concorrente |
| `d7083f5` | perf(deals): busca preços de todas as lojas em paralelo com ATL e keyshop | PRF-006 | 2 (+78/−26) | Passo 6.6: `load()` longo |
| `ab6099b` | perf(game): guarda o appdetails da Steam por 5 minutos e junta pedidos iguais | PRF-004 | 3 (+196/−11) | Passo 6.4: Enriquecimento Steam repetido |
| `3655c53` | perf(game): consulta o Room uma vez por lote e busca getGameInfo em paralelo | PRF-003 | 2 (+84/−11) | Passo 6.3: Consultas em lote |
| `997490b` | perf(my-list): atualiza menor preço, preços e keyshop em lote | PRF-002 | 8 (+212/−24) | Passo 6.2: Refresh da Minha Lista |
| `04b2fb1` | perf(media): vídeo da descrição só toca após o toque e pausa em segundo plano | PRF-001, FRT-003 | 2 (+115/−34) | Passo 6.1: Vídeos da descrição |
| `78e7f7f` | perf(ui): usa AsyncImage com placeholder nos cards, no carrossel e nas conquistas | PRF-005 | 3 (+52/−54) | Passo 6.5: Shimmer das conquistas |
| `6a26ef2` | refactor(network): deriva todos os clientes OkHttp de um cliente base e usa-o no Coil | RED-002 | 3 (+63/−30) | Passo 6.8: OkHttp base compartilhado |
| `212d171` | chore(release): bump versão para 1.25.20 | — | 2 (+3/−3) | Passo Bump da Onda 6: Bump 1.25.20 (versionCode 45) |
| `8edf328` | docs: atualizar documentação para v1.25.20 | — | 3 (+46/−1) | Passo Bump da Onda 6: Bump 1.25.20 (versionCode 45) |
| `2634812` | refactor(settings): lê a versão do app em runtime | QLD-006 | 1 (+13/−1) | Passo 7.6: Versão exibida |
| `f92c636` | fix(navigation): aceita o esquema dealhunter em minúsculas nos deep links | FRT-009 | 2 (+43/−26) | Passo 7.7: Deep links |
| `c70c3d6` | fix(backup): leva o banco na troca de aparelho | OPS-001 | 1 (+6/−4) | Passo 7.8: Transferência entre aparelhos |
| `1d19781` | fix(ui): garante área de toque de 48 dp nos botões de ícone | FRT-007 | 4 (+30/−26) | Passo 7.4: Área de toque |
| `83d4ba7` | fix(home): carrossel não avança sozinho com leitor de tela nem durante o arraste | FRT-006 | 1 (+23/−1) | Passo 7.3: Carrossel |
| `bfe28b6` | fix(ui): contraste AA nos textos secundários e tema só escuro | FRT-005 | 11 (+114/−49) | Passo 7.2: Contraste e tema |
| `d3df400` | feat(a11y): rótulos, headings e botão de alerta visível no card da Minha Lista | FRT-002, FRT-008 | 4 (+71/−21) | Passo 7.1 / 7.5: Acessibilidade de ações e títulos |
| `60d9167` | feat(data): exporta e importa Minha Lista, notas e alertas em JSON versionado | OPS-001 | 6 (+450/−0) | Passo 7.9: Backup em JSON |
| `e934259` | feat(settings): exportar e importar dados pelo seletor de arquivos | OPS-001 | 5 (+178/−2) | Passo 7.9: Backup em JSON |
| `79e03d6` | chore(release): bump versão para 1.25.21 | — | 1 (+2/−2) | Passo Bump da Onda 7: Bump 1.25.21 (versionCode 46) |
| `d4f9c4e` | docs: atualizar documentação para v1.25.21 | — | 3 (+41/−1) | Passo Bump da Onda 7: Bump 1.25.21 (versionCode 46) |
| `0ee63d2` | refactor(ui): remove features placeholder e componentes da Home sem uso | QLD-005 | 19 (+0/−754) | Passo 8.1: Código e dados sem uso |
| `31d688e` | refactor(domain): remove métodos e modelos de GameRepository sem chamador | QLD-005 | 5 (+1/−257) | Passo 8.1: Código e dados sem uso |
| `063e917` | refactor(data): remove repositório e DAOs sem uso e preferências órfãs | QLD-005 | 15 (+33/−367) | Passo 8.1: Código e dados sem uso |
| `c971587` | build: remove dependências sem uso (JavaMail, coil-gif, lottie, Hilt em core:ui) | QLD-005 | 5 (+0/−34) | Passo 8.1: Código e dados sem uso |
| `affaf06` | refactor(data)!: descarta tabelas sem uso na migração 22→23 | QLD-005 | 8 (+601/−92) | Passo 8.1: Código e dados sem uso |
| `071c721` | feat(diagnostics): buffer de avisos e erros, rota atual e saídas anteriores no diagnóstico | OBS-001, OBS-003 | 10 (+384/−13) | Passo 8.2: Diagnóstico |
| `15a0dde` | fix(data): propaga cancelamento nos repositórios e paging sources | CNF-003 | 13 (+136/−70) | Passo 8.3: Cancelamento de corrotinas |
| `86293be` | fix(notifications): propaga cancelamento no worker, runner e receivers | CNF-003 | 4 (+10/−1) | Passo 8.3: Cancelamento de corrotinas |
| `bbd3730` | fix(ui): propaga cancelamento nos ViewModels e no app | CNF-003 | 10 (+71/−52) | Passo 8.3: Cancelamento de corrotinas |
| `f7e203c` | chore(detekt): reativa TooGenericExceptionCaught, SwallowedException e UnusedPrivateMember | QLD-007 | 15 (+48/−11) | Passo 8.4: Regras do detekt |
| `9e727e1` | test(viewmodel): cobre HomeViewModel e MyListViewModel e atualiza TESTES.md | TST-005, DOC-002 | 7 (+409/−338) | Passo 8.5: Testes de ViewModel |
| `0fd718f` | refactor: unifica o limite de preço desatualizado e nomeia constantes | LNG-002 | 7 (+50/−13) | Passo 8.6: Constantes e limites |
| `7db4759` | ci: adiciona Dependabot semanal para Gradle e GitHub Actions | DVO-002 | 1 (+33/−0) | Passo 8.7: Dependabot |
| `ea079f3` | docs: alinha a documentação ao código, versiona o CLAUDE.md e cria os ADRs | DOC-001, DOC-002 | 24 (+330/−208) | Passo 8.8: Documentação |
| `8dab1b4` | chore(release): bump versão para 1.25.22 | — | 1 (+2/−2) | Passo Bump da Onda 8: Bump 1.25.22 (versionCode 47) |
| `0b5ab91` | docs: atualizar documentação para v1.25.22 | — | 4 (+70/−4) | Passo Bump da Onda 8: Bump 1.25.22 (versionCode 47) |
| `7f686ae` | docs: atualizar versão no roteiro de testes manuais | — | 1 (+1/−1) | Versão, CHANGELOG e documentação da onda |

## 3. Detalhamento por mudança

Todas as verificações abaixo vêm da coluna "Testes executados" do `execucao.md`. Quando não há teste automático, está dito.

### Onda 1

#### Passo 1.1 — Testes que falhavam por dependência do Android

- **Commits:** `80d00c6`
- **Apontamentos atendidos:** TST-001 (Alta) — Corrigido
- **O que mudou e impacto:** `LruCache` do Android substituído por um LRU em Kotlin puro (sincronizado). Comportamento igual para o usuário; as 22 falhas da linha de base deixam de existir e a suíte passa a poder ser o gate.
- **Verificação e proteção contra regressão:** `:core:data:testDebugUnitTest` — 60 ok; suíte completa 108 ok
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 1.2 / 1.3 — CI em todas as branches e PRs

- **Commits:** `6046c31`
- **Apontamentos atendidos:** DVO-001 (Alta) — Parcial (1.3 é manual)
- **O que mudou e impacto:** O workflow roda em push de qualquer branch e em todo PR. A proteção da `master` exigindo o check "Build & Unit Tests" é configuração do GitHub e **não foi aplicada** (passo seu).
- **Verificação e proteção contra regressão:** YAML validado; o CI só prova no GitHub, no primeiro push
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 1.4 — Teste da cadeia de migrações do Room

- **Commits:** `c67b4cc`
- **Apontamentos atendidos:** TST-003 (Alta) — Corrigido, com ajuste do plano
- **O que mudou e impacto:** `MigrationChainTest` roda as migrações 9→21 num SQLite em memória (`sqlite-jdbc`, dependência só de teste) e compara com os schemas exportados. Ajuste: JVM em vez de `androidTest`, porque não há aparelho aqui. Sem efeito em runtime.
- **Verificação e proteção contra regressão:** `MigrationChainTest` 2 ok; mutação de controle (coluna `steamText` com tipo errado na 16→17) fez o teste falhar
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 1.5 — Migração 2→3 incompleta no `alert_log`

- **Commits:** `3a8d5d0`
- **Apontamentos atendidos:** DAD-001 (Alta) — Corrigido
- **O que mudou e impacto:** A migração 2→3 passa a completar as colunas de `alert_log`; quem atualiza de v1/v2 deixa de travar e mantém as linhas. Dados: preserva dados de instalações muito antigas.
- **Verificação e proteção contra regressão:** Teste novo falhou antes da correção e passa depois; suíte completa 111 ok
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 1.6 — Preferências corrompidas travavam o app

- **Commits:** `552024b`
- **Apontamentos atendidos:** CNF-002 (Alta) — Corrigido
- **O que mudou e impacto:** `ReplaceFileCorruptionHandler` nos DataStores: arquivo corrompido volta aos padrões em vez de derrubar o app. Escritas sem tratamento ficaram para o CNF-003 (Onda 8).
- **Verificação e proteção contra regressão:** `PreferencesCorruptionTest` 3 ok (inclui controle sem handler lançando `CorruptionException`); `ViewModeTest` 2 ok
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 1.7 — Chave de API colada com espaço ou quebra de linha

- **Commits:** `b2a52d6`
- **Apontamentos atendidos:** SEG-002 (Média) — Corrigido
- **O que mudou e impacto:** A credencial é normalizada (trim e remoção de quebras) antes de gravar e de ir ao header; caractere inválido vira "inválida" no card, nunca mais derruba o app em loop.
- **Verificação e proteção contra regressão:** `ApiCredentialsTest` 5, `IgdbAuthInterceptorTest` 4, `ApiKeyRepositoryImplTest` 5; sem a guarda, o interceptor lança `IllegalArgumentException` (mutação de controle)
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 1.8 — Exceção em `getGame` derrubava a tela

- **Commits:** `c9202f3`
- **Apontamentos atendidos:** CNF-004 (Alta) — Corrigido
- **O que mudou e impacto:** Exceção na carga do detalhe vira estado de erro com "Tentar novamente".
- **Verificação e proteção contra regressão:** `GameDetailViewModelTest` 2 ok; falhava antes com `IllegalStateException` não tratada
- **Como reverter:** Reverter o commit isolado basta.

#### Bump da Onda 1 — Bump 1.25.15 (versionCode 40)

- **Commits:** `103d6f8`, `612593e`
- **Apontamentos atendidos:** — (D12, um bump por onda)
- **O que mudou e impacto:** Versão e documentação da onda.
- **Verificação e proteção contra regressão:** Gate completo.
- **Como reverter:** Reverter os dois commits.

### Onda 2

#### Passo 2.1 — "Configurar agora" não fazia nada

- **Commits:** `456629a`
- **Apontamentos atendidos:** FRT-001 (Alta) — Corrigido
- **O que mudou e impacto:** O botão abre a tela de Configurações. Comportamento visível.
- **Verificação e proteção contra regressão:** Compilação, detekt, ktlint; fluxo de tela é manual
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 2.2 — Mensagens de erro técnicas na tela

- **Commits:** `421d76c`
- **Apontamentos atendidos:** FRT-004 (Média) — Corrigido, com desvio de Q11
- **O que mudou e impacto:** `Throwable.toUserMessage()` traduz as mensagens técnicas de erro para português. Desvio: o texto fica no mapeador, não em `strings.xml`, porque os ViewModels guardam `String` e não têm `Context`.
- **Verificação e proteção contra regressão:** `UserMessageTest` 8 ok
- **Como reverter:** Reverter o commit isolado basta (o teste do 1.8 volta ao texto cru).

#### Passo 2.3 — Detalhe sem cache e sem rede ficava vazio

- **Commits:** `73c425b`
- **Apontamentos atendidos:** CNF-001 (Alta) — Corrigido
- **O que mudou e impacto:** Mostra erro com "Tentar novamente".
- **Verificação e proteção contra regressão:** 3 testes novos; o de "sem cache e sem rede" falhava antes
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 2.4 — Rede de proteção do feed de Deals

- **Commits:** `5f880d4`
- **Apontamentos atendidos:** TST-004 (Média) — Corrigido
- **O que mudou e impacto:** Testes de caracterização do `DealsPagingSource`, sem mudança de comportamento.
- **Verificação e proteção contra regressão:** 9 testes de caracterização, todos passam antes de mexer no código
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 2.5 — Keyshop de outra moeda vencia a comparação

- **Commits:** `bfe87be`
- **Apontamentos atendidos:** COR-001 (Alta) — Corrigido
- **O que mudou e impacto:** O preço keyshop só vale se a moeda for a da oferta; some o "Keyshop" falso na melhor oferta.
- **Verificação e proteção contra regressão:** Teste "keyshop em dólar" falhava antes; novo `PopularDealsPagingSourceTest`
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 2.6 — Comparação de lojas misturava moedas

- **Commits:** `6ed3607`
- **Apontamentos atendidos:** COR-009 (Média) — Corrigido
- **O que mudou e impacto:** Preços de outra moeda não entram na comparação da loja líder; a consulta passa a pedir cupons.
- **Verificação e proteção contra regressão:** Teste "ignora preços em outra moeda" falhava antes; teste novo de `vouchers = true`
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 2.7 — Feed Popular encerrava cedo

- **Commits:** `127f9b4`
- **Apontamentos atendidos:** COR-008 (Média) — Corrigido, com efeito visível
- **O que mudou e impacto:** Aceita até 8 lotes vazios antes de encerrar; a primeira carga da Home "Populares" pode trazer mais de 10 jogos.
- **Verificação e proteção contra regressão:** 3 testes do PagingSource e 1 da Home falhavam antes (mutação de controle confirmou o da Home)
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 2.8 — Loja identificada por substring

- **Commits:** `6279cb8`
- **Apontamentos atendidos:** COR-010 (Média) — Corrigido
- **O que mudou e impacto:** Casamento por palavra inteira: Beamdog, Headup, Battlestate e "Original…" deixam de ser tratados como EA/Battle.net.
- **Verificação e proteção contra regressão:** 4 testes de falso positivo falhavam antes; 2 de nomes conhecidos passavam antes e depois
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 2.9 — Data de lançamento lida de dois jeitos

- **Commits:** `7c3bc91`
- **Apontamentos atendidos:** COR-006 (Média) — Corrigido (validar em aparelho)
- **O que mudou e impacto:** Uma única função de parse; data ilegível gera `Timber.w` em vez de passar em branco.
- **Verificação e proteção contra regressão:** 5 testes novos; na JVM `Instant.parse` já aceita deslocamento, então **não há teste vermelho**: o ganho em Android 8–13 só se vê em aparelho
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 2.10 — Jogos repetidos na lista de Deals

- **Commits:** `8ce85fe`
- **Apontamentos atendidos:** DAD-002 (Média) — Corrigido, com ajuste do plano
- **O que mudou e impacto:** Deduplicação no `PagingSource` (e não no ViewModel), zerada a cada refresh.
- **Verificação e proteção contra regressão:** 2 testes novos falhavam antes
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 2.11 — Alerta com limite de desconto abaixo de 1%

- **Commits:** `5fe6176`
- **Apontamentos atendidos:** COR-002 (Alta) — Corrigido
- **O que mudou e impacto:** Limite abaixo de 1% nunca dispara (o padrão de 0% gerava alertas falsos em massa); o slider vai de 5% a 100%, padrão 50%. Dados: alertas antigos com limite abaixo de 1% deixam de disparar.
- **Verificação e proteção contra regressão:** Teste do limite zero falhava antes
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 2.12 — Vírgula descartada no preço-alvo

- **Commits:** `125bdde`
- **Apontamentos atendidos:** COR-003 (Alta) — Corrigido
- **O que mudou e impacto:** Aceita `49,90`, `49.90` e `1.000,00`; o campo mostra erro visível quando inválido (antes a vírgula era descartada e 49,90 virava 4990).
- **Verificação e proteção contra regressão:** Testes do parser; fluxo de tela é manual
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 2.13 — Alerta de preço máximo e jogo grátis

- **Commits:** `471acd3`
- **Apontamentos atendidos:** COR-012 (Média) — Corrigido (D7 = A)
- **O que mudou e impacto:** `MAX_PRICE` dispara com R$ 0 e `cut = 100`; R$ 0 sem corte (dado ausente) continua ignorado.
- **Verificação e proteção contra regressão:** Teste do jogo grátis falhava antes
- **Como reverter:** Reverter o commit isolado basta.

#### Bump da Onda 2 — Bump 1.25.16 (versionCode 41)

- **Commits:** `6c8eea1`, `5ad4575`
- **Apontamentos atendidos:** — (D12)
- **O que mudou e impacto:** Versão e documentação da onda.
- **Verificação e proteção contra regressão:** Gate completo.
- **Como reverter:** Reverter os dois commits.

### Onda 3

#### Passo 3.1 — Hora injetável no use case

- **Commits:** `d172fa0`
- **Apontamentos atendidos:** TST-006 (Média) — Corrigido
- **O que mudou e impacto:** `Clock` injetável (base para `Clock.fixed` nos testes). Sem efeito em runtime.
- **Verificação e proteção contra regressão:** Suíte completa
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 3.2 — Teste do use case de alertas

- **Commits:** —
- **Apontamentos atendidos:** TST-002 (parte 1) — Absorvido
- **O que mudou e impacto:** Nenhuma mudança além do 3.3.
- **Verificação e proteção contra regressão:** Já coberto pelos testes criados no passo 2.11
- **Como reverter:** —

#### Passo 3.3 — Lógica de alertas fora do Worker

- **Commits:** `353ba03`
- **Apontamentos atendidos:** ARQ-002, TST-002 (Alta) — Corrigido (ARQ-002 parcial; ver 5.9)
- **O que mudou e impacto:** Nasce o `PriceAlertRunner` sem dependência de Android; o `PriceAlertWorker` só orquestra. Os alertas passam a ser testáveis na JVM.
- **Verificação e proteção contra regressão:** Testes de caracterização do runner antes e depois da extração
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 3.4 — Serviço de monitoramento duplicado

- **Commits:** `5447e4d`
- **Apontamentos atendidos:** ASY-001, SOP-001 (Alta) — Corrigido, com desvio
- **O que mudou e impacto:** `PriceMonitorService` removido; o `setForeground` do worker passa a ser opcional. As permissões `FOREGROUND_SERVICE*` ficam (o worker as exige). Operação: um só caminho de verificação.
- **Verificação e proteção contra regressão:** Suíte completa; `setForeground` recusado não é testável sem WorkManager/Robolectric (roteiro manual)
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 3.5 — `runCatching` engolia cancelamento no runner

- **Commits:** `35d5898`
- **Apontamentos atendidos:** CNF-003 (base) — Corrigido
- **O que mudou e impacto:** Introduz `suspendRunCatching` (core/domain) e o aplica ao runner.
- **Verificação e proteção contra regressão:** Teste: cancelamento é relançado
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 3.6 — Alerta perdido se a notificação falhasse

- **Commits:** `82c0024`
- **Apontamentos atendidos:** ASY-003 (Alta) — Corrigido
- **O que mudou e impacto:** O `alert_log` é gravado antes de notificar e desfeito se a notificação falhar; sem permissão de notificação, nada é gravado.
- **Verificação e proteção contra regressão:** Testes novos falhavam antes
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 3.7 — Lote com falha era ignorado em silêncio

- **Commits:** `a881ed3`
- **Apontamentos atendidos:** ASY-002 (Alta) — Corrigido
- **O que mudou e impacto:** Lote com falha refaz a verificação (retry até 5 vezes) e depois termina como falha, com motivo registrado.
- **Verificação e proteção contra regressão:** Testes novos falhavam antes
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 3.8 — Filtro de lojas mutilava o snapshot

- **Commits:** `673f0b3`
- **Apontamentos atendidos:** COR-004 (Alta) — Corrigido
- **O que mudou e impacto:** O snapshot da lista guarda os preços de todas as lojas; o filtro de lojas vale só para o disparo. Dados: o próximo refresh grava o snapshot completo.
- **Verificação e proteção contra regressão:** Testes novos falhavam antes; 1 teste existente ajustado (ver abaixo)
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 3.9 — Preço keyshop vencido nos alertas

- **Commits:** `cd8f8c6`
- **Apontamentos atendidos:** COR-005 (Alta) — Corrigido
- **O que mudou e impacto:** O keyshop é consultado antes de comparar e só vale se tiver até 24 h. **Banco v22**: coluna `saved_games.keyshopUpdatedAt`.
- **Verificação e proteção contra regressão:** `MigrationChainTest` falhou antes da migração; 4 testes novos do runner
- **Como reverter:** Não reverter sozinho: o banco ficaria v22 sem migração; exige reverter com o commit de migração e não há downgrade.

#### Passo 3.10 / 3.11 — Dedup por ciclo e limpeza do `alert_log`

- **Commits:** `500449b`, `803c3f8`
- **Apontamentos atendidos:** COR-007 (Alta), DAD-005, DAD-004 (Média) — Corrigido
- **O que mudou e impacto:** Deduplicação por ciclo agendado; renotifica se o preço cair abaixo do último aviso. O `alert_log` sobrevive a "Limpar cache" e à troca de horário; remover um jogo remove o alerta; a poda não apaga jogos salvos.
- **Verificação e proteção contra regressão:** Testes de ciclo novos; Teste da poda falhou antes (mutação confirmada com o SQL antigo)
- **Como reverter:** Reverter os commits isolados.

#### Passo 3.12 — Reinício do app ao trocar a chave ITAD

- **Commits:** —
- **Apontamentos atendidos:** ASY-003 (D8) — Investigado, sem mudança
- **O que mudou e impacto:** Concluí que o reinício não é necessário para a rede (o interceptor lê a chave a cada requisição). **Decisão sua pendente** (ver §5).
- **Verificação e proteção contra regressão:** Investigação (abaixo, ocorrência 8)
- **Como reverter:** —

#### Passo 3.13 — Status da verificação e catch-up

- **Commits:** `d5753fa`
- **Apontamentos atendidos:** OBS-002, ASY-004 (Média) — Corrigido
- **O que mudou e impacto:** `AlertRunRecorder`/`AlertRunStatusStore` gravam o resultado de cada execução; a tela mostra OK, parcial n/m ou falha com motivo; ciclo perdido há mais de 2 h roda na abertura, no boot e na atualização.
- **Verificação e proteção contra regressão:** 12 testes novos (saúde, registrador, relatório)
- **Como reverter:** Reverter o commit isolado basta.

#### Bump da Onda 3 — Bump 1.25.17 (versionCode 42)

- **Commits:** `3ed6029`, `c51e13e`
- **Apontamentos atendidos:** — (D12)
- **O que mudou e impacto:** Versão e documentação da onda.
- **Verificação e proteção contra regressão:** Gate completo.
- **Como reverter:** Reverter os dois commits.

### Onda 4

#### Passo 4.1 — Debug e release no mesmo package

- **Commits:** `1c528c1`
- **Apontamentos atendidos:** SEG-001 (Alta) — Corrigido
- **O que mudou e impacto:** O debug ganha `applicationIdSuffix ".debug"`; os dois convivem com dados separados. **O app de uso diário passa a ser o release assinado pela sua chave.** A rotação da chave não foi feita (D4).
- **Verificação e proteção contra regressão:** `assembleDebug` e `assembleRelease`: `applicationId` `com.dealhunter.app.debug` × `com.dealhunter.app`
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 4.2 — Testar chave gravava a chave

- **Commits:** `7a26a1f`
- **Apontamentos atendidos:** SEG-003 (Média) — Corrigido, contrato interno alterado
- **O que mudou e impacto:** Testar não grava mais; 401/403 deixam de se confundir com falha de rede (`KeyCheck`). Vale para ITAD, GG.deals e IGDB.
- **Verificação e proteção contra regressão:** 5 testes de repositório e 5 de interceptor novos
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 4.3 — Recuperação das chaves caía em texto puro

- **Commits:** `8831cf2`
- **Apontamentos atendidos:** SEG-004 (Alta) — Corrigido
- **O que mudou e impacto:** Só corrupção real apaga o arquivo; não há mais cópia em `SharedPreferences` sem criptografia; aviso na tela; migra e apaga o `_plain` antigo. Dados: o arquivo `_plain`, se existir, é removido.
- **Verificação e proteção contra regressão:** Testes do recuperador com falhas de cada tipo
- **Como reverter:** Reverter o commit isolado basta (não restaura o `_plain` apagado).

#### Passo 4.4 — Campos de chave

- **Commits:** `f3666ca`
- **Apontamentos atendidos:** SEG-008 (Baixa) — Corrigido
- **O que mudou e impacto:** `KeyboardType.Password`, sem autocorreção, e `FLAG_SECURE` só na tela de Configurações.
- **Verificação e proteção contra regressão:** Compilação e lint; efeito só no aparelho (roteiro manual)
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 4.5 — Links externos

- **Commits:** `30bc41e`
- **Apontamentos atendidos:** SEG-005 (Média) — Corrigido
- **O que mudou e impacto:** Só abre `http` e `https`; recusa os demais esquemas.
- **Verificação e proteção contra regressão:** 2 testes (esquemas aceitos e recusados)
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 4.6 — Atalhos estáticos

- **Commits:** `aa17a3d`
- **Apontamentos atendidos:** SEG-006 (Baixa) — Corrigido
- **O que mudou e impacto:** `targetPackage` por `resValue` (o debug sobrescreve por causa do sufixo).
- **Verificação e proteção contra regressão:** Build debug e release; roteiro manual
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 4.7 — Log de crash perdia o mais recente

- **Commits:** `414ab7a`
- **Apontamentos atendidos:** SEG-007, CNF-005 (Média) — Corrigido
- **O que mudou e impacto:** O limite de tamanho cortava o crash mais recente; o log migra para `files/diagnostics/`.
- **Verificação e proteção contra regressão:** 4 testes novos (limite preserva o mais recente, rotação, gravação atômica, `.tmp` ignorado)
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 4.8 — Conteúdo adulto da Steam

- **Commits:** `41b91b6`
- **Apontamentos atendidos:** PRV-002 (Média) — Corrigido (D11)
- **O que mudou e impacto:** Nova preferência `allow_mature_content`, ligada por padrão (sem restrição), com opção em Configurações; controla o cookie do age gate.
- **Verificação e proteção contra regressão:** Padrão ligado = comportamento anterior; teste do interceptor com a opção ligada e desligada
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 4.9 — Workflow do CI

- **Commits:** `3140606`
- **Apontamentos atendidos:** DVO-003 (Média) — Corrigido (validar no push)
- **O que mudou e impacto:** Permissões mínimas, SHAs fixos nas ações, gitleaks e sem APK debug como artefato.
- **Verificação e proteção contra regressão:** YAML válido; só comprova no primeiro push
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 4.10 — Política de privacidade

- **Commits:** `a0125e8`
- **Apontamentos atendidos:** PRV-001 (Média) — Corrigido
- **O que mudou e impacto:** Tabelas de dados reescritas a partir do código (o que é enviado a cada API).
- **Verificação e proteção contra regressão:** Revisão por você
- **Como reverter:** Reverter o commit isolado basta.

#### Bump da Onda 4 — Bump 1.25.18 (versionCode 43)

- **Commits:** `cbc5dce`, `30c0777`
- **Apontamentos atendidos:** — (D12)
- **O que mudou e impacto:** Versão e documentação da onda.
- **Verificação e proteção contra regressão:** Gate completo.
- **Como reverter:** Reverter os dois commits.

### Onda 5

#### Passo 5.1 / 5.2 — Golden master da melhor oferta

- **Commits:** `3ee5e9b`
- **Apontamentos atendidos:** TST-004 (parte 2), QLD-001 (parte 1) — Corrigido
- **O que mudou e impacto:** Testes de caracterização da melhor oferta (sem desconto, com desconto, mínimo histórico, grátis, keyshop BRL e USD, ignorado). Sem mudança de comportamento.
- **Verificação e proteção contra regressão:** Os 11 casos passaram antes e depois da mudança de módulo
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 5.3 — Percentual de desconto unificado

- **Commits:** `d7d7101`
- **Apontamentos atendidos:** COR-011 (Média) — Corrigido
- **O que mudou e impacto:** `discountPercent` único em `core/domain/pricing` (truncamento, como o `cut` da ITAD). **Diferença declarada:** 25,00 sobre 49,99 mostra 49% em todas as telas (antes 49% ou 50%).
- **Verificação e proteção contra regressão:** Golden master e feeds passam sem alteração
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 5.4 / 5.5 / 5.8 — Duplicações do pipeline de deals

- **Commits:** `a8177ee`
- **Apontamentos atendidos:** QLD-001, QLD-002, QLD-008 (Alta/Média/Baixa) — Parcial
- **O que mudou e impacto:** Cópias idênticas viraram funções de domínio. **Não feito:** `DealEnricher` injetável (a E/S das três fontes difere) e campo `source` em `Deal` (mexeria em Room e mapeadores).
- **Verificação e proteção contra regressão:** Feeds e golden master passam sem alteração
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 5.6 — `getGamePrices` e voucher em branco

- **Commits:** `e9ca9b2`
- **Apontamentos atendidos:** QLD-009 (Baixa) — Corrigido
- **O que mudou e impacto:** Carrega também a flag H/N e normaliza voucher em branco. Diferença declarada.
- **Verificação e proteção contra regressão:** Testes do repositório passam
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 5.7 — "Grátis" por dado ausente

- **Commits:** `67780f6`
- **Apontamentos atendidos:** DAD-003 (Média) — Parcial
- **O que mudou e impacto:** "Grátis" exige preço 0 **e** corte 100. **Não feito:** DTO com `amount` nulo (cerca de 30 usos) e `PriceFormatter` (ainda mostra "GRÁTIS" para 0,0 sem corte).
- **Verificação e proteção contra regressão:** Teste novo
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 5.9–5.11 — Refatorações estruturais

- **Commits:** —
- **Apontamentos atendidos:** ARQ-001, ARQ-003, LNG-001 (Média/Média/Baixa); ARQ-002 (parte 2) — Adiado
- **O que mudou e impacto:** Não executados: runner sem DAOs, interfaces de domínio para as 12 features e use cases/`DescriptionParser`. Sem efeito visível e alto risco sem aparelho (ocorrência 14).
- **Verificação e proteção contra regressão:** —
- **Como reverter:** —

#### Bump da Onda 5 — Bump 1.25.19 (versionCode 44)

- **Commits:** `fa2c972`, `d008a0b`
- **Apontamentos atendidos:** — (D12)
- **O que mudou e impacto:** Versão e documentação da onda.
- **Verificação e proteção contra regressão:** Gate completo.
- **Como reverter:** Reverter os dois commits.

### Onda 6

#### Passo 6.1 — Vídeos da descrição

- **Commits:** `04b2fb1`
- **Apontamentos atendidos:** PRF-001, FRT-003 (Alta/Média) — Corrigido (D3)
- **O que mudou e impacto:** Poster com play; um vídeo por vez; pausa em `ON_STOP`; o trailer pede foco de áudio. Menos CPU/rede/bateria na tela de detalhe.
- **Verificação e proteção contra regressão:** Compilação e suíte; **só o roteiro manual valida**
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 6.2 — Refresh da Minha Lista

- **Commits:** `997490b`
- **Apontamentos atendidos:** PRF-002 (Média) — Parcial (D10)
- **O que mudou e impacto:** Refresh em lote, no máximo uma vez por hora. **Não feito:** `.flowOn(Dispatchers.Default)`.
- **Verificação e proteção contra regressão:** Sem testes de ViewModel (não existiam); lógica nova testada nos repositórios
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 6.3 — Consultas em lote

- **Commits:** `3655c53`
- **Apontamentos atendidos:** PRF-003 (Média) — Parcial
- **O que mudou e impacto:** `getByIds` em blocos de 500 e `getGameInfo` com 4 em paralelo. **Não feito:** projeção leve de colunas.
- **Verificação e proteção contra regressão:** Testes do repositório passam
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 6.4 — Enriquecimento Steam repetido

- **Commits:** `ab6099b`
- **Apontamentos atendidos:** PRF-004 (Média) — Parcial
- **O que mudou e impacto:** Memoização de 5 minutos. **Não feito:** coluna `steamEnrichedAt` (exigiria migração).
- **Verificação e proteção contra regressão:** Testes do repositório passam
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 6.5 — Shimmer das conquistas

- **Commits:** `78e7f7f`
- **Apontamentos atendidos:** PRF-005 (Baixa) — Corrigido
- **O que mudou e impacto:** Perde o shimmer (vira cinza): menos recomposição.
- **Verificação e proteção contra regressão:** Suíte; roteiro manual
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 6.6 — `load()` longo

- **Commits:** `d7083f5`
- **Apontamentos atendidos:** PRF-006 (Baixa) — Corrigido
- **O que mudou e impacto:** Dividido em `enrichPage()`; sem mudança de comportamento.
- **Verificação e proteção contra regressão:** Os 9 testes anteriores do feed passam sem alteração
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 6.7 — Retry de HTTP 429

- **Commits:** `fde54f8`
- **Apontamentos atendidos:** RED-001 (Média) — Corrigido
- **O que mudou e impacto:** Orçamento de 8 s e 2 tentativas de 1 a 4 s; `Retry-After` > 4 s devolve o 429 na hora; chamada cancelada não espera.
- **Verificação e proteção contra regressão:** Sem MockWebServer no projeto: testado com `Interceptor.Chain` falso e `sleeper` injetável
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 6.8 — OkHttp base compartilhado

- **Commits:** `6a26ef2`
- **Apontamentos atendidos:** RED-002 (Média) — Corrigido
- **O que mudou e impacto:** Cliente base `@Named("base")`; os 10 clientes derivam dele; o Coil usa o mesmo (pool de conexões único).
- **Verificação e proteção contra regressão:** Grafo do Hilt compila (`assembleDebug`); roteiro manual
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 6.9 — Descoberta do endpoint do HLTB

- **Commits:** `19f6eba`
- **Apontamentos atendidos:** RED-003, CNC-001 (Média) — Corrigido
- **O que mudou e impacto:** Limita a 30 chunks, 2 MB por resposta e 10 s no total; fallback de falha não é guardado (nova tentativa em 5 min); 404 também invalida o cache.
- **Verificação e proteção contra regressão:** Testes do repositório passam
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 6.10 — Token IGDB concorrente

- **Commits:** `674de5f`, `4570926`
- **Apontamentos atendidos:** CNC-002 (Média) — Corrigido (D6 = A)
- **O que mudou e impacto:** Duas requisições simultâneas terminam com o token novo; novo campo **Client Secret** em Configurações gera e renova o token no app.
- **Verificação e proteção contra regressão:** Teste existente: só o construtor de `ApiKeyRepositoryImplTest` ganhou 1 parâmetro
- **Como reverter:** Reverter os dois commits.

#### Bump da Onda 6 — Bump 1.25.20 (versionCode 45)

- **Commits:** `212d171`, `8edf328`
- **Apontamentos atendidos:** — (D12)
- **O que mudou e impacto:** Versão e documentação da onda.
- **Verificação e proteção contra regressão:** Gate completo.
- **Como reverter:** Reverter os dois commits.

### Onda 7

#### Passo 7.1 / 7.5 — Acessibilidade de ações e títulos

- **Commits:** `d3df400`
- **Apontamentos atendidos:** FRT-002, FRT-008 (Média/Baixa) — Corrigido
- **O que mudou e impacto:** `onClickLabel`/`role`, `heading()` e botão de alerta visível no card da Minha Lista; strings novas em `strings.xml` de game-detail e my-list.
- **Verificação e proteção contra regressão:** Compilação e suíte; roteiro manual (TalkBack)
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 7.2 — Contraste e tema

- **Commits:** `bfe28b6`
- **Apontamentos atendidos:** FRT-005 (Média) — Corrigido, com desvio (D9)
- **O que mudou e impacto:** Alphas de texto elevados ao mínimo AA; `LightColorScheme` removido; cores dinâmicas só trocam o destaque. Desvio: `Color.kt` intocado (os tokens já passavam).
- **Verificação e proteção contra regressão:** Suíte (326)
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 7.3 — Carrossel

- **Commits:** `83d4ba7`
- **Apontamentos atendidos:** FRT-006 (Baixa) — Corrigido
- **O que mudou e impacto:** Sem avanço automático com leitor de tela nem durante o arraste.
- **Verificação e proteção contra regressão:** Roteiro manual (TalkBack)
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 7.4 — Área de toque

- **Commits:** `1d19781`
- **Apontamentos atendidos:** FRT-007 (Baixa) — Corrigido
- **O que mudou e impacto:** `IconButton` com 48 dp; só o ícone fica menor.
- **Verificação e proteção contra regressão:** Compilação e suíte; roteiro manual
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 7.6 — Versão exibida

- **Commits:** `2634812`
- **Apontamentos atendidos:** QLD-006 (Baixa) — Corrigido
- **O que mudou e impacto:** A versão vem do `PackageManager`; o bump só mexe em `app/build.gradle.kts`.
- **Verificação e proteção contra regressão:** Compilação e suíte
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 7.7 — Deep links

- **Commits:** `f92c636`
- **Apontamentos atendidos:** FRT-009 (Baixa) — Corrigido
- **O que mudou e impacto:** Aceita `dealHunter://` e `dealhunter://`; `home` e `events` ganham intent-filter.
- **Verificação e proteção contra regressão:** Compilação; roteiro manual (adb)
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 7.8 — Transferência entre aparelhos

- **Commits:** `c70c3d6`
- **Apontamentos atendidos:** OPS-001 (parte 1, Média) — Corrigido
- **O que mudou e impacto:** O banco entra na transferência direta entre aparelhos; chaves e DataStore seguem excluídos.
- **Verificação e proteção contra regressão:** Roteiro manual
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 7.9 — Backup em JSON

- **Commits:** `60d9167`, `e934259`
- **Apontamentos atendidos:** OPS-001 (parte 2, Média) — Corrigido (D1)
- **O que mudou e impacto:** Exportar/importar Minha Lista, notas, tags e alertas num JSON versionado, pelo seletor de arquivos. Sem preços e sem chaves. A importação valida tudo antes de gravar, só adiciona, e limita a 5.000 itens/5 MB.
- **Verificação e proteção contra regressão:** Suíte (337)
- **Como reverter:** Reverter os dois commits.

#### Bump da Onda 7 — Bump 1.25.21 (versionCode 46)

- **Commits:** `79e03d6`, `d4f9c4e`
- **Apontamentos atendidos:** — (D12)
- **O que mudou e impacto:** Versão e documentação da onda.
- **Verificação e proteção contra regressão:** Gate completo (337 testes).
- **Como reverter:** Reverter os dois commits.

### Onda 8

#### Passo 8.1 — Código e dados sem uso

- **Commits:** `0ee63d2`, `31d688e`, `063e917`, `c971587`, `affaf06`
- **Apontamentos atendidos:** QLD-005 (Média) — Corrigido
- **O que mudou e impacto:** Remove os módulos `wishlist`/`collection`/`stores`, 5 componentes da Home, 5 métodos de repositório, 4 DAOs, o `WishlistRepository`, preferências órfãs e a configuração de e-mail/WhatsApp (as chaves antigas, inclusive a senha SMTP em texto puro, são apagadas no start). Remove JavaMail, activation, coil-gif, lottie e Hilt/KSP de `core:ui`. **Banco v23:** `DROP TABLE` de `deals`, `wishlist`, `search_history` e `price_history`. Rotas `wishlist`/`collection`/`stores` deixam de existir (nunca foram acessíveis pela UI).
- **Verificação e proteção contra regressão:** Compilação e suíte; grep vazio dos símbolos; Suíte; Suíte; `assembleRelease` (R8) compila; Suíte (338)
- **Como reverter:** Reverter as camadas na ordem inversa; o banco v23 **não volta** para a v22 (sem downgrade): usuários já migrados perdem as 4 tabelas (que estavam sem uso).

#### Passo 8.2 — Diagnóstico

- **Commits:** `071c721`
- **Apontamentos atendidos:** OBS-001, OBS-003 (Média) — Corrigido (D2)
- **O que mudou e impacto:** `LogBuffer` com os últimos 200 avisos/erros (chaves redigidas), `CrashReporter` com rota atual e horário ISO com fuso, `ExitReasonRecorder` (ANR/crash nativo, Android 11+) e anexo no Compartilhar.
- **Verificação e proteção contra regressão:** Suíte (349)
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 8.3 — Cancelamento de corrotinas

- **Commits:** `15a0dde`, `86293be`, `bbd3730`
- **Apontamentos atendidos:** CNF-003 (Média) — Corrigido, com desvio
- **O que mudou e impacto:** 121 `runCatching` viraram `suspendRunCatching` e 28 `catch (Exception)` ganharam rethrow de `CancellationException`, só em contexto suspend. Efeito: sair de uma tela não mostra mais erro falso de cancelamento.
- **Verificação e proteção contra regressão:** Suíte (350)
- **Como reverter:** Reverter os três commits (ou um por camada).

#### Passo 8.4 — Regras do detekt

- **Commits:** `f7e203c`
- **Apontamentos atendidos:** QLD-007 (Baixa) — Corrigido, com desvio
- **O que mudou e impacto:** Reativa `TooGenericExceptionCaught`, `SwallowedException` e `UnusedPrivateMember` sem ignorar `@Composable`. Desvio: um `detektBaseline` regenerado com 44 `catch` antigos.
- **Verificação e proteção contra regressão:** detekt
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 8.5 — Testes de ViewModel

- **Commits:** `9e727e1`
- **Apontamentos atendidos:** TST-005 (Média) — Parcial
- **O que mudou e impacto:** `HomeViewModelTest` e `MyListViewModelTest`; o teste expôs e corrigiu um bug da Home (erro da carga sobrescrevia o bloqueio sem chave ITAD). `TESTES.md` reescrito. `SettingsViewModel`, `DealsViewModel` e `SearchViewModel` seguem sem teste.
- **Verificação e proteção contra regressão:** Suíte (363)
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 8.6 — Constantes e limites

- **Commits:** `0fd718f`
- **Apontamentos atendidos:** LNG-002 (Baixa) — Corrigido
- **O que mudou e impacto:** Um só limite de 24 h para "preço desatualizado" (`PriceFreshness`), `STORE_LEADER_TOLERANCE` nomeado, durações com `kotlin.time`.
- **Verificação e proteção contra regressão:** Suíte (366)
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 8.7 — Dependabot

- **Commits:** `7db4759`
- **Apontamentos atendidos:** DVO-002 (Baixa) — Corrigido
- **O que mudou e impacto:** Atualizações semanais de Gradle e GitHub Actions, só abrindo PRs.
- **Verificação e proteção contra regressão:** — (CI do GitHub valida)
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 8.8 — Documentação

- **Commits:** `ea079f3`
- **Apontamentos atendidos:** DOC-001, DOC-002 (Média/Baixa) — Corrigido
- **O que mudou e impacto:** Docs alinhadas ao código (banco v23, módulos, privacidade), `CLAUDE.md` versionado, 7 ADRs em `docs/adr`, item de docs no template de PR; COR-012 acrescentado ao `relatorio.md`.
- **Verificação e proteção contra regressão:** Revisão por você
- **Como reverter:** Reverter o commit isolado basta.

#### Passo 8.9 — Integração

- **Commits:** —
- **Apontamentos atendidos:** PRC-001 (Baixa) — Manual (seu)
- **O que mudou e impacto:** PR, merge, tags e proteção da `master` ficam com você.
- **Verificação e proteção contra regressão:** —
- **Como reverter:** —

#### Bump da Onda 8 — Bump 1.25.22 (versionCode 47)

- **Commits:** `8dab1b4`, `0b5ab91`
- **Apontamentos atendidos:** — (D12)
- **O que mudou e impacto:** Versão e documentação da onda.
- **Verificação e proteção contra regressão:** Gate completo (366 testes) e `assembleRelease`.
- **Como reverter:** Reverter os dois commits.

## 4. Mudanças fora dos apontamentos

- **Bumps de versão e CHANGELOG** (`103d6f8`, `6c8eea1`, `3ed6029`, `cbc5dce`, `fa2c972`, `212d171`, `79e03d6`, `8dab1b4` e os commits `docs: atualizar documentação`): decisão D12 (um bump por onda). Sem efeito de código além de `versionCode`/`versionName`.
- **`77342c8`, `7f686ae` e os commits de `docs(revisao)`:** registro do roteiro de testes manuais pedido pelo usuário; só documentação.
- **Correção da Home sem chave ITAD (`9e727e1`):** bug real descoberto pelo teste novo do 8.5 (o erro da carga sobrescrevia o estado "bloqueado"); corrigido junto com o teste.

## 5. Pendências

| ID | Severidade | Desfecho | Motivo | Próximo passo sugerido |
| --- | --- | --- | --- | --- |
| ARQ-001 | Média | Adiado | Features dependem de classes concretas de `core:data`; refatoração em 12 módulos sem efeito visível e arriscada sem aparelho (passo 5.10) | Rodada própria, com interfaces de domínio por feature |
| ARQ-003 | Média | Adiado | Use cases só repassam; mover regras exige o 5.10 e testes de UI (passo 5.11) | Depois do ARQ-001 |
| ARQ-002 | Média | Parcial | Runner testável (3.3), mas ainda usa DAOs; o passo 5.9 (via repositórios) não foi feito | Passo 5.9 |
| LNG-001 | Baixa | Adiado | Nomes totalmente qualificados; mexe em muitos arquivos sem ganho (passo 5.11) | Junto com a rodada de arquitetura |
| QLD-001 / QLD-002 / QLD-008 | Alta/Média/Baixa | Parcial | Cópias idênticas unificadas; falta o `DealEnricher` injetável e o campo `source` em `Deal` (mexe em Room) | Rodada de arquitetura |
| DAD-003 | Média | Parcial | Falta DTO com `amount` nulo (cerca de 30 usos) e o `PriceFormatter` ainda mostra "GRÁTIS" para 0,0 sem corte | Rodada própria |
| TST-005 | Média | Parcial | Só `HomeViewModel` e `MyListViewModel` têm teste; faltam Settings, Deals, Search e UI Compose | Ampliar aos poucos |
| PRF-002 / PRF-003 / PRF-004 | Média | Parcial | Faltam `.flowOn(Default)`, projeção leve de colunas e a coluna `steamEnrichedAt` (migração) | Medir em aparelho antes |
| QLD-003 / QLD-004 | Média | Adiado | `GameRepositoryImpl` (1955 linhas) e `GameDetailScreen` (2495 linhas); alto risco visual sem teste de UI | Depois das rodadas de arquitetura e testes de UI |
| ARQ-004 | Baixa | Adiado | `core:domain` como módulo JVM depende do ARQ-001 | Depois do ARQ-001 |
| SEG-009 | Baixa | Adiado | `security-crypto` alfa: migrar para Keystore/Tink exige migração de dados (D5 = A) | Revisão própria |
| PRF-007 | Baixa | Adiado | Baseline Profile e Macrobenchmark exigem aparelho | Quando houver aparelho |
| DVO-001 | Alta | Parcial | Falta proteger a `master` exigindo o check do CI (1.3, configuração externa) | Você: ajuste no GitHub |
| PRC-001 | Baixa | Manual | PR, merge e tags (8.9) | Você |
| ASY-003 (D8) | — | Decisão pendente | 3.12: o reinício do app ao trocar a chave ITAD não é necessário para a rede; recomendação: removê-lo e invalidar os Pagers | Você decide |
| QLD-007 | Baixa | Com desvio | 44 `catch` genéricos antigos ficaram no baseline do detekt (8.4, ocorrência 21) | Você aprova ou peço a correção um a um |

**Passos manuais a cargo do usuário:** proteger a `master` (1.3); `git push` da branch e conferência do CI; abrir PR e fazer merge de `fix/crashes` e `revisao/2026-12-17-geral`; criar as tags `v1.25.x` retroativas; GitHub Release do 1.25.22; rodar o `testes-manuais.md` num aparelho com dados reais. A rotação da chave de assinatura não foi feita (D4: só o usuário tem a keystore).

## 6. Riscos residuais e recomendações

- **Sem teste em aparelho.** A migração 21→23 foi provada na JVM com linhas reais, mas o primeiro start com dados reais é o item mais importante do roteiro manual. Faça um backup (Configurações) antes.
- **Alertas de preço dependem do fabricante.** Alarmes exatos podem ser adiados por economia de bateria; o status da verificação (3.13) e o catch-up cobrem o caso, mas vale observar no uso real se o aviso chega no horário.
- **Percentual e "grátis"** (5.3, 5.7): confira uma oferta de borda (keyshop vs. loja) e um jogo realmente grátis; o `PriceFormatter` ainda tem a ressalva do DAD-003.
- **Cancelamento de corrotinas** (8.3): troca em massa de `runCatching`; observe se alguma tela deixou de mostrar um erro que antes aparecia.
- **Áreas a revisar de novo:** arquitetura (ARQ-001/003), repositório e tela de detalhe grandes (QLD-003/004), cobertura de testes de UI, proteção da `master` e do CI no primeiro push, `security-crypto` alfa.

## 7. Rastreabilidade

- Relatório de apontamentos: `relatorio.md`
- Plano aprovado: `plano.md`
- Registro passo a passo: `execucao.md`
- Roteiro de testes manuais: `testes-manuais.md`
