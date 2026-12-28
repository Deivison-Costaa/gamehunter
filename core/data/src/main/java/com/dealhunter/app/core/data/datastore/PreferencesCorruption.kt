package com.dealhunter.app.core.data.datastore

import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import timber.log.Timber

/**
 * Se o arquivo de preferências estiver corrompido, o DataStore passa a usar preferências vazias
 * (valores padrão) em vez de lançar exceção a cada leitura e derrubar o app na abertura.
 */
internal val preferencesCorruptionHandler: ReplaceFileCorruptionHandler<Preferences> =
    ReplaceFileCorruptionHandler { erro ->
        Timber.e(erro, "DataStore de preferências corrompido: restaurando os padrões")
        emptyPreferences()
    }
