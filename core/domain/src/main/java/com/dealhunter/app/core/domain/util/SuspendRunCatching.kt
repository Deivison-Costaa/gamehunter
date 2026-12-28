package com.dealhunter.app.core.domain.util

import kotlin.coroutines.cancellation.CancellationException

/**
 * Como `runCatching`, mas relança [CancellationException]. O `runCatching` comum engole o
 * cancelamento de corrotina, e um trabalho cancelado (ex.: worker interrompido pelo sistema)
 * seguiria rodando e tratando o cancelamento como "erro de rede". Use dentro de funções
 * `suspend` e de lambdas que chamam código suspenso.
 */
inline fun <T> suspendRunCatching(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Throwable) {
    Result.failure(e)
}
