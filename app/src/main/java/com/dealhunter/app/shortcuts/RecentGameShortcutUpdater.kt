package com.dealhunter.app.shortcuts

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.core.net.toUri
import com.dealhunter.app.R
import com.dealhunter.app.core.domain.model.SavedGame
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RecentGameShortcutUpdater
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) {
        fun update(mostRecent: SavedGame?) {
            if (mostRecent == null || mostRecent.title.isBlank()) {
                runCatching { ShortcutManagerCompat.removeDynamicShortcuts(context, listOf(SHORTCUT_ID_RECENT)) }
                return
            }

            val intent =
                Intent(Intent.ACTION_VIEW, "dealHunter://game/${mostRecent.gameId}".toUri())
                    .setPackage(context.packageName)

            val shortcut =
                ShortcutInfoCompat
                    .Builder(context, SHORTCUT_ID_RECENT)
                    .setShortLabel(mostRecent.title.take(SHORT_LABEL_MAX))
                    .setLongLabel(mostRecent.title.take(LONG_LABEL_MAX))
                    .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher))
                    .setIntent(intent)
                    .build()

            // pushDynamicShortcut pode lançar IllegalStateException (rate limit do ShortcutManager)
            // ou SecurityException em alguns OEMs. runCatching evita que o erro mate o fluxo
            // de atualização de shortcuts permanentemente no processo atual.
            runCatching { ShortcutManagerCompat.pushDynamicShortcut(context, shortcut) }
        }

        companion object {
            private const val SHORTCUT_ID_RECENT = "shortcut_recent_game"
            private const val SHORT_LABEL_MAX = 10
            private const val LONG_LABEL_MAX = 25
        }
    }
