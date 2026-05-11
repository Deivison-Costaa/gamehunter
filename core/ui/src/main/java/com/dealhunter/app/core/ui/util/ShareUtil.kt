package com.dealhunter.app.core.ui.util

import android.content.Context
import androidx.core.app.ShareCompat
import com.dealhunter.app.core.domain.model.AllTimeLow
import com.dealhunter.app.core.domain.model.Game
import com.dealhunter.app.core.domain.model.Price

object ShareUtil {
    fun buildGameDealShareText(
        game: Game,
        bestPrice: Price,
        allTimeLow: AllTimeLow?,
    ): String {
        val title = game.title
        val current = PriceFormatter.format(bestPrice.current, bestPrice.currency)
        val regular = PriceFormatter.format(bestPrice.regular, bestPrice.currency)
        val store = bestPrice.storeName
        val cut = bestPrice.cut
        val url = bestPrice.url

        val sb = StringBuilder()

        if (cut > 0) {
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
            sb
                .append("De ")
                .append(regular)
                .append(" por ")
                .append(current)
                .append('\n')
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

        val isHistoricalLow = bestPrice.flag == "H" ||
            bestPrice.flag == "N" ||
            (allTimeLow != null && bestPrice.current <= allTimeLow.price)
        if (isHistoricalLow && cut > 0) {
            sb.append("🔥 Menor preço histórico — vou comprar antes que suba!\n")
        }

        sb.append('\n').append(url).append("\n\nvia GameHunter")
        return sb.toString()
    }

    fun shareGameDeal(
        context: Context,
        game: Game,
        bestPrice: Price,
        allTimeLow: AllTimeLow?,
    ) {
        val text = buildGameDealShareText(game, bestPrice, allTimeLow)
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
