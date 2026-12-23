package com.dealhunter.app.core.network

/** Define se a loja da Steam pode receber o cookie que pula a verificação de idade. */
fun interface MatureContentPolicy {
    fun isAllowed(): Boolean

    /** Política padrão: permitido (comportamento anterior à existência da preferência). */
    object AllowAll : MatureContentPolicy {
        override fun isAllowed(): Boolean = true
    }
}
