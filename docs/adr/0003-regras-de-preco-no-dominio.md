# 0003 — Regras de preço vivem em `core:domain`

**Contexto.** Desconto, melhor oferta, selos HOT/ATL e "grátis" eram recalculados de formas diferentes em cada tela, e a mesma oferta aparecia com percentuais e selos divergentes.

**Decisão.** As regras ficam em `core/domain/pricing` (`DealPricing`, `BestOfferResolver`, `PriceFreshness`), sem dependência de Android, com testes (incluindo um golden master da melhor oferta). Telas, paging sources e repositórios só chamam essas funções.

**Consequências.** Uma regra nova ou corrigida vale em todo o app de uma vez. Quem precisar de um número de preço novo deve estender `pricing`, não calcular na tela.
