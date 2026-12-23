package com.dealhunter.app.core.notifications

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import androidx.core.app.NotificationCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PriceAlertNotifier
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : AlertNotifier {
        private companion object {
            const val NOTIFICATION_ID_TEST = 1002
        }

        private val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        fun notifyTest() {
            val notification =
                NotificationCompat
                    .Builder(context, PriceAlertNotificationChannel.CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_notification)
                    .setContentTitle("🔔 Notificação de teste")
                    .setContentText("As notificações do GameHunter estão funcionando!")
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setAutoCancel(true)
                    .build()

            notificationManager.notify(NOTIFICATION_ID_TEST, notification)
        }

        override fun areNotificationsEnabled(): Boolean {
            if (!notificationManager.areNotificationsEnabled()) return false
            val channel = notificationManager.getNotificationChannel(PriceAlertNotificationChannel.CHANNEL_ID)
            return channel == null || channel.importance != NotificationManager.IMPORTANCE_NONE
        }

        override fun notifyDeals(matches: List<MatchingDeal>) {
            if (matches.isEmpty()) return

            val isSingle = matches.size == 1
            val first = matches.first()

            val title =
                if (isSingle) {
                    "🔔 ${first.gameTitle}"
                } else {
                    "🔔 ${matches.size} jogos em promoção"
                }

            val summary =
                if (isSingle) {
                    "${formatPrice(first.price, first.currency)} na ${first.storeName} (-${first.discount}%)"
                } else {
                    matches.joinToString(" · ") { it.gameTitle }
                }

            // Deep link: lista se múltiplos, jogo específico se único.
            // requestCode derivado do URI garante PendingIntents distintos por destino —
            // evita que múltiplas notificações simultâneas sobrescrevam o intent uma da outra.
            val deepLink =
                if (isSingle) {
                    Uri.parse("dealHunter://game/${first.gameId}")
                } else {
                    Uri.parse("dealHunter://my-list")
                }
            val notificationId = deepLink.toString().hashCode().let { if (it == Int.MIN_VALUE) 0 else Math.abs(it) }
            val pendingIntent =
                PendingIntent.getActivity(
                    context,
                    notificationId,
                    Intent(Intent.ACTION_VIEW, deepLink).apply {
                        // Só este app trata o deep link: nenhum outro app pode capturar o intent.
                        setPackage(context.packageName)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )

            val inboxStyle = NotificationCompat.InboxStyle().setSummaryText("Alertas de Preço")
            matches.forEach { match ->
                inboxStyle.addLine(
                    "${match.gameTitle}  ${formatPrice(match.price, match.currency)} na ${match.storeName} (-${match.discount}%)",
                )
            }

            val largeIcon =
                context.packageManager.getApplicationIcon(context.packageName).let { drawable ->
                    if (drawable is BitmapDrawable) {
                        drawable.bitmap
                    } else {
                        val size = 96
                        Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).also { bitmap ->
                            val canvas = Canvas(bitmap)
                            drawable.setBounds(0, 0, size, size)
                            drawable.draw(canvas)
                        }
                    }
                }

            val notification =
                NotificationCompat
                    .Builder(context, PriceAlertNotificationChannel.CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_notification)
                    .setLargeIcon(largeIcon)
                    .setContentTitle(title)
                    .setContentText(summary)
                    .setStyle(inboxStyle)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setContentIntent(pendingIntent)
                    .setAutoCancel(true)
                    .build()

            notificationManager.notify(notificationId, notification)
        }

        private fun formatPrice(
            amount: Double,
            currency: String,
        ): String = if (currency == "BRL") {
            // BRL sempre usa vírgula decimal: "R$ 19,99"
            "R$ ${String.format(java.util.Locale.US, "%.2f", amount).replace('.', ',')}"
        } else {
            // Demais moedas usam ponto decimal padrão internacional: "USD 19.99"
            "$currency ${String.format(java.util.Locale.US, "%.2f", amount)}"
        }
    }
