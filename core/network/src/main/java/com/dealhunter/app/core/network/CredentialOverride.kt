package com.dealhunter.app.core.network

/**
 * Cabeçalhos internos usados só para testar uma credencial candidata sem gravá-la: os
 * interceptors de autenticação, ao encontrá-los, usam o valor da requisição no lugar da
 * credencial salva e removem o cabeçalho antes de enviar (nunca saem para a rede).
 */
object CredentialOverride {
    const val KEY = "X-Credential-Override-Key"
    const val CLIENT_ID = "X-Credential-Override-Client-Id"
    const val TOKEN = "X-Credential-Override-Token"
}
