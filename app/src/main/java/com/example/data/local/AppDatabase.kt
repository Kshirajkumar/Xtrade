package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        TradeEntity::class,
        TradeImageEntity::class,
        AccountEntity::class,
        PlaybookEntity::class,
        MistakeTagEntity::class,
        ReminderEntity::class,
        CoachThreadEntity::class,
        CoachMessageEntity::class,
        CachedModelEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun tradeDao(): TradeDao
    abstract fun accountDao(): AccountDao
    abstract fun playbookDao(): PlaybookDao
    abstract fun mistakeTagDao(): MistakeTagDao
    abstract fun reminderDao(): ReminderDao
    abstract fun coachDao(): CoachDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `accounts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `broker` TEXT NOT NULL,
                        `accountType` TEXT NOT NULL,
                        `currency` TEXT NOT NULL,
                        `startingBalance` REAL NOT NULL,
                        `defaultRiskPercent` REAL NOT NULL,
                        `maxDailyLossAmount` REAL NOT NULL,
                        `maxTradesPerDay` INTEGER NOT NULL,
                        `maxConsecutiveLosses` INTEGER NOT NULL,
                        `colorIndex` INTEGER NOT NULL,
                        `isDefault` INTEGER NOT NULL,
                        `isArchived` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("ALTER TABLE `trades` ADD COLUMN `accountId` INTEGER")
                db.execSQL("ALTER TABLE `trades` ADD COLUMN `accountName` TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_trades_accountId` ON `trades` (`accountId`)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `trades` ADD COLUMN `preTradeAnalysis` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `trades` ADD COLUMN `postTradeReview` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `trades` ADD COLUMN `lessonsLearned` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `trades` ADD COLUMN `plannedRiskLeft` REAL NOT NULL DEFAULT 1.0")
                db.execSQL("ALTER TABLE `trades` ADD COLUMN `plannedRiskRight` REAL NOT NULL DEFAULT 2.0")
                db.execSQL("ALTER TABLE `trades` ADD COLUMN `tradeRating` REAL NOT NULL DEFAULT 5.0")
                db.execSQL("ALTER TABLE `trades` ADD COLUMN `customTagsCsv` TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "glass_ledger.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .addCallback(SeedCallback(context.applicationContext))
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }

    private class SeedCallback(private val context: Context) : Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            CoroutineScope(Dispatchers.IO).launch {
                val database = getInstance(context)
                // Seed starter Playbooks & Mistake Tags & Session Alerts only (zero fake trades!)
                val playbooks = listOf(
                    PlaybookEntity(
                        name = "London Breakout",
                        description = "Range break of Asian session high/low at London open with volume expansion.",
                        rulesCsv = "Asian range defined|HTF bias aligned|No high-impact news in 15m|RR >= 1:2",
                        preferredInstruments = "EURUSD, GBPUSD, GBPJPY, XAUUSD",
                        preferredSession = "LONDON"
                    ),
                    PlaybookEntity(
                        name = "NY Reversal Sweep",
                        description = "Liquidity sweep of London session extreme during NY killzone.",
                        rulesCsv = "Liquidity sweep confirmed|Market structure shift|Fair value gap entry|Risk <= 1%",
                        preferredInstruments = "NAS100, US30, XAUUSD, EURUSD",
                        preferredSession = "LDN_NY_OVERLAP"
                    ),
                    PlaybookEntity(
                        name = "Supply & Demand Pullback",
                        description = "Continuation entry from fresh HTF orderblock in trending market.",
                        rulesCsv = "Fresh unmitigated zone|Strong impulse departure|Confirmation candle|SL behind structure",
                        preferredInstruments = "XAUUSD, NAS100, USDJPY",
                        preferredSession = "NEW_YORK"
                    )
                )
                playbooks.forEach { database.playbookDao().insert(it) }

                val mistakes = listOf(
                    MistakeTagEntity(label = "FOMO Entry", category = "Psychology"),
                    MistakeTagEntity(label = "Moved Stop Loss", category = "Risk"),
                    MistakeTagEntity(label = "Revenge Trade", category = "Psychology"),
                    MistakeTagEntity(label = "Early Exit", category = "Execution"),
                    MistakeTagEntity(label = "Oversized Lot", category = "Risk"),
                    MistakeTagEntity(label = "Traded Against HTF", category = "Analysis"),
                    MistakeTagEntity(label = "Overtraded Session", category = "Discipline"),
                    MistakeTagEntity(label = "Ignored News", category = "Preparation")
                )
                mistakes.forEach { database.mistakeTagDao().insert(it) }

                // Default DST-aware session open alerts (disabled until user opts in via Sessions tab)
                val sessionAlerts = listOf(
                    ReminderEntity(
                        type = "SESSION",
                        title = "London Session Prep",
                        message = "15 min until London open — mark Asian high/low and review key levels.",
                        sessionKey = "LONDON",
                        offsetMinutes = -15,
                        hour = 7,
                        minute = 45,
                        daysOfWeekCsv = "1,2,3,4,5",
                        checklistCsv = "Check economic calendar|Mark Asian High/Low|Verify daily risk cap",
                        enabled = false,
                        requestCode = 1001
                    ),
                    ReminderEntity(
                        type = "SESSION",
                        title = "New York Open Alert",
                        message = "London/NY overlap starting — peak volatility on Gold, EURUSD, NAS100 & US30.",
                        sessionKey = "NEW_YORK",
                        offsetMinutes = -10,
                        hour = 13,
                        minute = 20,
                        daysOfWeekCsv = "1,2,3,4,5",
                        checklistCsv = "Review London structure|Check US news releases|Wait for liquidity sweep",
                        enabled = false,
                        requestCode = 1002
                    ),
                    ReminderEntity(
                        type = "REVIEW_NUDGE",
                        title = "Post-Session Journal Review",
                        message = "Log today's trades, attach chart screenshots, and score rule adherence.",
                        hour = 20,
                        minute = 0,
                        daysOfWeekCsv = "1,2,3,4,5",
                        checklistCsv = "Attach entry/exit charts|Tag emotions & mistakes|Write 1 key takeaway",
                        enabled = false,
                        requestCode = 1003
                    )
                )
                sessionAlerts.forEach { database.reminderDao().insert(it) }
            }
        }
    }
}
