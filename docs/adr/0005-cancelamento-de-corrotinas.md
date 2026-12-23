# 0005 — `suspendRunCatching` e cancelamento sempre propagado

**Contexto.** `runCatching` e `catch (Exception)` engolem `CancellationException`: laços seguiam depois do cancelamento e ViewModels gravavam "Job was cancelled" como erro na tela.

**Decisão.** Em código que suspende, use `suspendRunCatching` (`core/domain/util`) ou relance `CancellationException` antes de `catch (Exception)`. `runCatching` puro só em código sem suspensão (parse, conversores). O detekt reativou `TooGenericExceptionCaught` e `SwallowedException`; os `catch` genéricos antigos estão nos baselines, que só podem diminuir.

**Consequências.** Cancelamento (troca de tela, worker interrompido) deixa de aparecer como falha. Catch genérico novo precisa de justificativa explícita.
