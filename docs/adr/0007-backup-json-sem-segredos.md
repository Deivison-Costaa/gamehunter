# 0007 — Backup em JSON versionado, sem chaves de API

**Contexto.** Trocar de aparelho perdia a Minha Lista; o backup em nuvem do Android exclui o banco e as chaves (que dependem do Keystore do aparelho de origem).

**Decisão.** Configurações exporta/importa um JSON (`"app":"gamehunter"`, `"version":1`) pelo seletor de arquivos, com Minha Lista, notas, tags e alertas. **Sem preços** (o app busca de novo) e **sem chaves de API** (segredo fora do arquivo). Importar valida tudo antes de gravar, só adiciona e ignora alertas de jogos que não estão na lista. O banco também entra na transferência direta entre aparelhos (`device-transfer`).

**Consequências.** O arquivo é seguro de guardar no Drive. As chaves precisam ser digitadas de novo no aparelho novo. Mudança incompatível do formato exige subir `version`.
