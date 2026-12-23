package com.dealhunter.app.core.ui.components

enum class ViewMode {
    GRID,
    LIST,
    ;

    companion object {
        /** Converte o texto gravado nas preferências; valor ausente ou desconhecido volta para [GRID]. */
        fun fromName(name: String?): ViewMode = entries.firstOrNull { it.name == name } ?: GRID
    }
}
