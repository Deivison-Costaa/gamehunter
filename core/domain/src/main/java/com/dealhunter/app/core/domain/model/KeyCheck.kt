package com.dealhunter.app.core.domain.model

/** Resultado do teste de uma chave de API ou credencial. */
enum class KeyCheck {
    /** O serviço aceitou a credencial. */
    VALID,

    /** O serviço respondeu e recusou a credencial (401/403 ou resposta de chave inválida). */
    INVALID,

    /** Não foi possível validar: sem rede, tempo esgotado ou serviço indisponível. */
    UNAVAILABLE,
}
