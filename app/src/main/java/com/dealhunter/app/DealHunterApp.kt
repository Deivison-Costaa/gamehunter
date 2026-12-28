package com.dealhunter.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import com.dealhunter.app.core.data.database.DatabaseCleanup
import com.dealhunter.app.core.data.datastore.ApiKeyDataStore
import com.dealhunter.app.core.data.datastore.NotificationConfigDataStore
import com.dealhunter.app.core.data.diagnostics.CrashReporter
import com.dealhunter.app.core.data.diagnostics.ExitReasonRecorder
import com.dealhunter.app.core.data.diagnostics.LogBuffer
import com.dealhunter.app.core.domain.repository.MyListRepository
import com.dealhunter.app.core.domain.util.suspendRunCatching
import com.dealhunter.app.core.notifications.PriceAlertNotificationChannel
import com.dealhunter.app.core.notifications.PriceAlertScheduler
import com.dealhunter.app.shortcuts.RecentGameShortcutUpdater
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okio.Path.Companion.toPath
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Named

@HiltAndroidApp
class DealHunterApp :
    Application(),
    Configuration.Provider,
    SingletonImageLoader.Factory {
    @Inject lateinit var workerFactory: HiltWorkerFactory

    // Mesmo cliente base das APIs (pool de conexões e threads compartilhados); Lazy porque o Coil
    // pode pedir o loader antes de a injeção terminar.
    @Inject
    @Named("base")
    lateinit var baseHttpClient: dagger.Lazy<OkHttpClient>

    @Inject lateinit var databaseCleanup: DatabaseCleanup

    @Inject lateinit var apiKeyDataStore: ApiKeyDataStore

    @Inject lateinit var priceAlertScheduler: PriceAlertScheduler

    @Inject lateinit var myListRepository: MyListRepository

    @Inject lateinit var notificationConfigDataStore: NotificationConfigDataStore

    @Inject lateinit var recentGameShortcutUpdater: RecentGameShortcutUpdater

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val workManagerConfiguration: Configuration
        get() =
            Configuration
                .Builder()
                .setWorkerFactory(workerFactory)
                .build()

    override fun newImageLoader(context: PlatformContext): ImageLoader {
        val maxMemory = Runtime.getRuntime().maxMemory()
        return ImageLoader
            .Builder(context)
            .components { add(OkHttpNetworkFetcherFactory(callFactory = { baseHttpClient.get() })) }
            .memoryCache {
                MemoryCache
                    .Builder()
                    .maxSizeBytes((maxMemory * 0.20).toLong())
                    .build()
            }.diskCache {
                DiskCache
                    .Builder()
                    .directory(cacheDir.resolve("image_cache").absolutePath.toPath())
                    .maxSizeBytes(100L * 1024 * 1024)
                    .build()
            }.build()
    }

    override fun onCreate() {
        super.onCreate()
        // Antes de qualquer outra inicialização — capture crashes mesmo se algo abaixo falhar.
        CrashReporter.install(this)
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }
        // Também em release: guarda os últimos avisos e erros (sem chaves de API) para o diagnóstico.
        Timber.plant(LogBuffer.Tree())
        PriceAlertNotificationChannel.createChannel(this)
        // warmup() é aguardado antes de schedule() e de qualquer ViewModel que possa
        // disparar requests de rede — interceptors leem snapshot em memória e retornam
        // null enquanto o warmup não completar, causando 401 no primeiro launch.
        appScope.launch {
            apiKeyDataStore.warmup()
            // Alarme agendado após warmup para que getSchedule() já tenha credenciais
            // disponíveis caso precise delas; encapsula IOException de DataStore.
            suspendRunCatching { priceAlertScheduler.schedule() }
                .onFailure { Timber.e(it, "DealHunterApp: falha ao agendar alarme") }
        }
        appScope.launch { databaseCleanup.pruneOldData() }
        // ANR e crash nativo de execuções anteriores entram no log de crash.
        appScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                ExitReasonRecorder.record(this@DealHunterApp)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.w(e, "DealHunterApp: falha ao registrar saídas anteriores")
            }
        }
        // Apaga chaves de configurações antigas de e-mail/WhatsApp (a senha SMTP ficava em texto puro).
        appScope.launch {
            try {
                notificationConfigDataStore.purgeLegacyKeys()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.w(e, "DealHunterApp: falha ao limpar chaves legadas")
            }
        }
        // Mantém o atalho dinâmico do jogo mais recente da Minha Lista em sincronia.
        // distinctUntilChanged em (gameId, title) ignora updates de pricesUpdatedAt.
        appScope.launch {
            myListRepository
                .getSavedGames()
                .map { it.firstOrNull() }
                .distinctUntilChanged { a, b -> a?.gameId == b?.gameId && a?.title == b?.title }
                .catch { Timber.e(it, "DealHunterApp: erro no flow de shortcuts") }
                .collect { recentGameShortcutUpdater.update(it) }
        }
    }
}
