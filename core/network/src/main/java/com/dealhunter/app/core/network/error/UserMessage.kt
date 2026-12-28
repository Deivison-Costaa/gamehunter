package com.dealhunter.app.core.network.error

import retrofit2.HttpException
import java.io.IOException
import java.io.InterruptedIOException

private const val HTTP_UNAUTHORIZED = 401
private const val HTTP_FORBIDDEN = 403
private const val HTTP_TOO_MANY_REQUESTS = 429
private const val HTTP_SERVER_ERROR_MIN = 500

/**
 * Converte uma falha técnica numa mensagem em português para a tela de erro.
 *
 * As mensagens cruas das exceções ("Unable to resolve host...", "HTTP 401") não ajudam o usuário e
 * saem em inglês. O texto fica aqui, e não em `strings.xml`, porque os ViewModels guardam a mensagem
 * como `String` no estado e não têm `Context`.
 */
fun Throwable.toUserMessage(): String = when (this) {
    is HttpException ->
        when (code()) {
            HTTP_UNAUTHORIZED, HTTP_FORBIDDEN -> "A chave de API foi recusada. Revise-a em Configurações."
            HTTP_TOO_MANY_REQUESTS -> "Muitas requisições em pouco tempo. Aguarde um instante e tente de novo."
            in HTTP_SERVER_ERROR_MIN..599 -> "O serviço está com problemas no momento. Tente de novo mais tarde."
            else -> "Não foi possível carregar os dados. Tente de novo."
        }
    is InterruptedIOException -> "A conexão demorou demais. Tente de novo."
    is IOException -> "Sem conexão com a internet. Verifique a rede e tente de novo."
    else -> "Não foi possível carregar os dados. Tente de novo."
}
