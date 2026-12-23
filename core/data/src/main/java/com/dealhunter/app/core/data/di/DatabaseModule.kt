package com.dealhunter.app.core.data.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.dealhunter.app.core.data.database.DealHunterDatabase
import com.dealhunter.app.core.data.database.dao.AlertLogDao
import com.dealhunter.app.core.data.database.dao.DealDao
import com.dealhunter.app.core.data.database.dao.EventCalendarCacheDao
import com.dealhunter.app.core.data.database.dao.GameDao
import com.dealhunter.app.core.data.database.dao.HltbCacheDao
import com.dealhunter.app.core.data.database.dao.PriceAlertDao
import com.dealhunter.app.core.data.database.dao.PriceHistoryDao
import com.dealhunter.app.core.data.database.dao.SavedGameDao
import com.dealhunter.app.core.data.database.dao.SearchHistoryDao
import com.dealhunter.app.core.data.database.dao.WishlistDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    // v1→v2: deals ganhou currency (antes não existia a coluna).
    private val MIGRATION_1_2 =
        object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE deals ADD COLUMN currency TEXT NOT NULL DEFAULT 'BRL'")
            }
        }

    // v2→v3: tabela price_alerts criada pela primeira vez e alert_log ganhou 6 colunas
    // (commit 54e2a2d). Sem elas o Room recusava o banco migrado e o app travava ao abrir.
    private val MIGRATION_2_3 =
        object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE alert_log ADD COLUMN storeName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE alert_log ADD COLUMN storeId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE alert_log ADD COLUMN alertType TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE alert_log ADD COLUMN threshold REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE alert_log ADD COLUMN discount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE alert_log ADD COLUMN dealUrl TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS price_alerts (
                        gameId TEXT NOT NULL PRIMARY KEY,
                        alertType TEXT NOT NULL,
                        threshold REAL NOT NULL,
                        storeIds TEXT NOT NULL DEFAULT '[]',
                        isEnabled INTEGER NOT NULL DEFAULT 1,
                        createdAt INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent(),
                )
            }
        }

    // v3→v4: deals ganhou voucher (coluna opcional de cupom).
    private val MIGRATION_3_4 =
        object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE deals ADD COLUMN voucher TEXT")
            }
        }

    private val MIGRATION_4_5 =
        object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE saved_games ADD COLUMN keyshopPrice REAL")
                db.execSQL("ALTER TABLE saved_games ADD COLUMN keyshopCurrency TEXT")
            }
        }

    private val MIGRATION_5_6 =
        object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE saved_games ADD COLUMN ignoreKeyshopFromBestPrice INTEGER NOT NULL DEFAULT 0")
            }
        }

    private val MIGRATION_6_7 =
        object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS hltb_cache (
                        queryNorm TEXT NOT NULL PRIMARY KEY,
                        matchedName TEXT NOT NULL,
                        releaseYear INTEGER,
                        mainHours REAL,
                        mainPlusHours REAL,
                        completionistHours REAL,
                        confidence REAL NOT NULL,
                        fetchedAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

    private val MIGRATION_7_8 =
        object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS event_calendar_cache (
                        cacheKey TEXT NOT NULL PRIMARY KEY,
                        payload TEXT NOT NULL,
                        fetchedAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

    // v10: adiciona coluna releaseDate (epoch millis) à tabela games.
    private val MIGRATION_9_10 =
        object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE games ADD COLUMN releaseDate INTEGER")
            }
        }

    // v13: adiciona coluna trailers (JSON List<GameTrailer>) à tabela games.
    private val MIGRATION_12_13 =
        object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE games ADD COLUMN trailers TEXT NOT NULL DEFAULT '[]'")
            }
        }

    // v22: registra quando o preço keyshop de cada jogo salvo foi consultado (0 = nunca), para o
    // alerta de preço ignorar um valor antigo. Linhas existentes ficam em 0 e são tratadas como
    // vencidas até a próxima consulta.
    private val MIGRATION_21_22 =
        object : Migration(21, 22) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE saved_games ADD COLUMN keyshopUpdatedAt INTEGER NOT NULL DEFAULT 0")
            }
        }

    // v21: adiciona steamCategories, achievementsTotal, achievementsHighlighted; força refetch em jogos Steam.
    private val MIGRATION_20_21 =
        object : Migration(20, 21) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE games ADD COLUMN steamCategories TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE games ADD COLUMN achievementsTotal INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE games ADD COLUMN achievementsHighlighted TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("UPDATE games SET cachedAt = 0 WHERE steamAppId IS NOT NULL")
            }
        }

    // v20: adiciona colunas minimumRequirements e recommendedRequirements; força refetch em jogos Steam.
    private val MIGRATION_19_20 =
        object : Migration(19, 20) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE games ADD COLUMN minimumRequirements TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE games ADD COLUMN recommendedRequirements TEXT NOT NULL DEFAULT ''")
                db.execSQL("UPDATE games SET cachedAt = 0 WHERE steamAppId IS NOT NULL")
            }
        }

    // v19: limpa description de jogos Steam corrompida por fetchSteamMedia que stripava HTML.
    private val MIGRATION_18_19 =
        object : Migration(18, 19) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE games SET description = '' WHERE steamAppId IS NOT NULL")
            }
        }

    // v18: limpa description para re-buscar com HTML cru (imagens passam a ser exibidas).
    private val MIGRATION_17_18 =
        object : Migration(17, 18) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE games SET description = ''")
            }
        }

    // v17: adiciona colunas de review Steam e força refetch para popular os novos campos.
    private val MIGRATION_16_17 =
        object : Migration(16, 17) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE games ADD COLUMN steamScore INTEGER")
                db.execSQL("ALTER TABLE games ADD COLUMN steamText TEXT")
                db.execSQL("ALTER TABLE games ADD COLUMN steamReviewCount INTEGER")
                db.execSQL("UPDATE games SET cachedAt = 0")
            }
        }

    // v16: limpa shortDescription para forçar re-fetch com l=brazilian (fix de idioma).
    private val MIGRATION_15_16 =
        object : Migration(15, 16) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE games SET shortDescription = ''")
            }
        }

    // v15: adiciona coluna shortDescription (texto resumido do topo da página Steam).
    private val MIGRATION_14_15 =
        object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE games ADD COLUMN shortDescription TEXT NOT NULL DEFAULT ''")
            }
        }

    // v14: força re-fetch de mídia para jogos Steam (steamAppId != NULL).
    // Limpa screenshotUrls e trailers em cache para que fetchSteamMedia rode novamente
    // com l=english (fix do campo movies[] ausente na resposta brasileira da Steam).
    // Jogos sem steamAppId mantêm screenshots do RAWG intactos.
    private val MIGRATION_13_14 =
        object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "UPDATE games SET screenshotUrls = '[]', trailers = '[]' WHERE steamAppId IS NOT NULL",
                )
            }
        }

    // v12: marca entidades parciais (developer='') como expiradas.
    // Registros criados por deals-enrichment (sem developer, genres, releaseDate)
    // tinham cachedAt=NOW e bloqueavam o fetch completo por 24h.
    // Com cachedAt=0 o novo check em getGame() (cachedAt > 0) força refetch.
    private val MIGRATION_11_12 =
        object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE games SET cachedAt = 0 WHERE developer = ''")
            }
        }

    // v11: força refetch de todos os jogos cacheados para popular releaseDate.
    // Linhas existentes pós-MIGRATION_9_10 vinham com releaseDate=NULL e o cache
    // de 24h impedia novo fetch — zerar cachedAt as marca como expiradas.
    private val MIGRATION_10_11 =
        object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE games SET cachedAt = 0")
            }
        }

    // v9: recria 'deals' com FOREIGN KEY(gameId) → games(id) ON DELETE CASCADE.
    // SQLite não suporta ALTER TABLE ADD FOREIGN KEY, então recriamos a tabela.
    private val MIGRATION_8_9 =
        object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE deals_new (
                        id TEXT NOT NULL PRIMARY KEY,
                        gameId TEXT NOT NULL,
                        title TEXT NOT NULL,
                        coverUrl TEXT,
                        salePrice REAL NOT NULL,
                        normalPrice REAL NOT NULL,
                        savings INTEGER NOT NULL,
                        storeName TEXT NOT NULL,
                        storeId TEXT NOT NULL,
                        dealUrl TEXT NOT NULL,
                        isATL INTEGER NOT NULL DEFAULT 0,
                        isFree INTEGER NOT NULL DEFAULT 0,
                        isHot INTEGER NOT NULL DEFAULT 0,
                        cachedAt INTEGER NOT NULL,
                        currency TEXT NOT NULL DEFAULT 'BRL',
                        voucher TEXT,
                        FOREIGN KEY(gameId) REFERENCES games(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                // Filtra deals órfãos (gameId sem game correspondente) antes de copiar — evita falha de FK.
                db.execSQL(
                    """
                    INSERT INTO deals_new
                    SELECT d.id, d.gameId, d.title, d.coverUrl, d.salePrice, d.normalPrice,
                           d.savings, d.storeName, d.storeId, d.dealUrl, d.isATL, d.isFree,
                           d.isHot, d.cachedAt, d.currency, d.voucher
                    FROM deals d
                    WHERE EXISTS (SELECT 1 FROM games g WHERE g.id = d.gameId)
                    """.trimIndent(),
                )
                db.execSQL("DROP TABLE deals")
                db.execSQL("ALTER TABLE deals_new RENAME TO deals")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_deals_gameId ON deals(gameId)")
            }
        }

    /** Todas as migrações, em ordem. Exposta ao módulo para os testes da cadeia de migração. */
    internal val ALL_MIGRATIONS: Array<Migration> =
        arrayOf(
            MIGRATION_1_2,
            MIGRATION_2_3,
            MIGRATION_3_4,
            MIGRATION_4_5,
            MIGRATION_5_6,
            MIGRATION_6_7,
            MIGRATION_7_8,
            MIGRATION_8_9,
            MIGRATION_9_10,
            MIGRATION_10_11,
            MIGRATION_11_12,
            MIGRATION_12_13,
            MIGRATION_13_14,
            MIGRATION_14_15,
            MIGRATION_15_16,
            MIGRATION_16_17,
            MIGRATION_17_18,
            MIGRATION_18_19,
            MIGRATION_19_20,
            MIGRATION_20_21,
            MIGRATION_21_22,
        )

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
    ): DealHunterDatabase = Room
        .databaseBuilder(context, DealHunterDatabase::class.java, DealHunterDatabase.DB_NAME)
        // Preserve user data (saved games, price alerts, wishlist) para qualquer versão ≥ 1.
        // v1-v3 agora têm migrations explícitas — não é mais necessário wipe destrutivo.
        // Apenas downgrade continua causando wipe (comportamento correto — impossível de reverter
        // colunas sem saber o estado anterior).
        .fallbackToDestructiveMigrationOnDowngrade()
        .addMigrations(*ALL_MIGRATIONS)
        // SQLite não habilita FK constraints por padrão — sem isto, ON DELETE CASCADE
        // declarado nas entidades (ex.: deals → games) é silenciosamente ignorado.
        .addCallback(
            object : RoomDatabase.Callback() {
                override fun onOpen(db: SupportSQLiteDatabase) {
                    db.execSQL("PRAGMA foreign_keys=ON")
                }
            },
        ).build()

    @Provides fun provideGameDao(db: DealHunterDatabase): GameDao = db.gameDao()

    @Provides fun provideDealDao(db: DealHunterDatabase): DealDao = db.dealDao()

    @Provides fun provideWishlistDao(db: DealHunterDatabase): WishlistDao = db.wishlistDao()

    @Provides fun provideSavedGameDao(db: DealHunterDatabase): SavedGameDao = db.savedGameDao()

    @Provides fun provideSearchHistoryDao(db: DealHunterDatabase): SearchHistoryDao = db.searchHistoryDao()

    @Provides fun provideAlertLogDao(db: DealHunterDatabase): AlertLogDao = db.alertLogDao()

    @Provides fun providePriceHistoryDao(db: DealHunterDatabase): PriceHistoryDao = db.priceHistoryDao()

    @Provides fun providePriceAlertDao(db: DealHunterDatabase): PriceAlertDao = db.priceAlertDao()

    @Provides fun provideHltbCacheDao(db: DealHunterDatabase): HltbCacheDao = db.hltbCacheDao()

    @Provides
    fun provideEventCalendarCacheDao(db: DealHunterDatabase): EventCalendarCacheDao = db.eventCalendarCacheDao()
}
