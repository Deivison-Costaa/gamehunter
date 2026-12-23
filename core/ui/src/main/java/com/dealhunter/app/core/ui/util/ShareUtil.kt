package com.dealhunter.app.core.ui.util

import android.content.Context
import androidx.core.app.ShareCompat
import com.dealhunter.app.core.domain.model.Game
import com.dealhunter.app.core.domain.pricing.BestOffer

object ShareUtil {
    fun buildGameDealShareText(
        game: Game,
        offer: BestOffer,
    ): String {
        val title = game.title
        val current = PriceFormatter.format(offer.currentPrice, offer.currency)
        val store = offer.storeName
        val cut = offer.cut
        val url = offer.url

        val sb = StringBuilder()

        if (cut > 0) {
            val regular = offer.regularPrice?.let { PriceFormatter.format(it, offer.currency) }
            sb
                .append("🎮 *")
                .append(title)
                .append("* por ")
                .append(current)
                .append(" na ")
                .append(store)
                .append(" (-")
                .append(cut)
                .append("%)\n")
            if (regular != null) {
                sb
                    .append("De ")
                    .append(regular)
                    .append(" por ")
                    .append(current)
                    .append('\n')
            }
        } else {
            sb
                .append("🎮 *")
                .append(title)
                .append("* — ")
                .append(current)
                .append(" na ")
                .append(store)
                .append('\n')
        }

        if (offer.isHistoricalLow && cut > 0) {
            sb.append("🔥 Menor preço histórico — vou comprar antes que suba!\n")
        }

        sb.append('\n').append(url).append("\n\nvia GameHunter")
        return sb.toString()
    }

    fun shareGameDeal(
        context: Context,
        game: Game,
        offer: BestOffer,
    ) {
        val text = buildGameDealShareText(game, offer)
        runCatching {
            ShareCompat
                .IntentBuilder(context)
                .setType("text/plain")
                .setText(text)
                .setChooserTitle("Compartilhar oferta")
                .startChooser()
        }
    }
}
