# 0006 — App só escuro, cores dinâmicas só no destaque

**Contexto.** O design é escuro (`#080B14`); o esquema claro nunca foi usado nem validado, e textos secundários com alpha baixo ficavam abaixo de 4,5:1.

**Decisão.** Não há tema claro. As cores dinâmicas (Material You) trocam apenas `primary`/`secondary`/`tertiary`; fundos, superfícies e textos são sempre os da marca. `ContrastTest` valida o contraste WCAG AA dos tokens, e a regra de alpha mínimo está no `CLAUDE.md`.

**Consequências.** Contraste garantido independentemente do papel de parede. Quem quiser um tema claro precisa criar o esquema, validar o contraste e adicionar a preferência de volta.
