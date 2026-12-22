package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(
    tableName = "trades",
    indices = [
        Index(value = ["ticketId"], unique = true),
        Index(value = ["entryTimeMillis"]),
        Index(value = ["instrument"]),
        Index(value = ["session"]),
        Index(value = ["accountId"])
    ]
)
data class TradeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ticketId: String? = null,
    val instrument: String,
    val assetClass: String, // FOREX, COMMODITY, INDEX
    val direction: String,  // LONG, SHORT
    val entryTimeMillis: Long,
    val exitTimeMillis: Long? = null,
    val entryPrice: Double,
    val stopLoss: Double? = null,
    val takeProfit: Double? = null,
    val exitPrice: Double? = null,
    val lotSize: Double,
    val grossPnl: Double = 0.0,
    val commission: Double = 0.0,
    val swap: Double = 0.0,
    val netPnl: Double = 0.0,
    val riskAmount: Double? = null,
    val rMultiple: Double? = null,
    val pipsOrPoints: Double? = null,
    val session: String, // SYDNEY, TOKYO, LONDON, NEW_YORK, LDN_NY_OVERLAP, OFF_HOURS
    val timeframe: String = "M15",
    val playbookId: Long? = null,
    val playbookName: String = "",
    val accountId: Long? = null,
    val accountName: String = "",
    val preEmotion: String = "Calm",
    val postEmotion: String = "Neutral",
    val mistakeTagsCsv: String = "",
    val ruleAdherenceScore: Int = 100, // 0..100
    val checklistJson: String = "",
    val notes: String = "",
    val preTradeAnalysis: String = "",
    val postTradeReview: String = "",
    val lessonsLearned: String = "",
    val plannedRiskLeft: Double = 1.0,
    val plannedRiskRight: Double = 2.0,
    val tradeRating: Float = 5.0f, // 1.0..10.0
    val customTagsCsv: String = "",
    val isClosed: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val broker: String = "",
    val accountType: String = "LIVE", // LIVE, DEMO, FUNDED, PROP_EVAL
    val currency: String = "USD",
    val startingBalance: Double = 10000.0,
    val defaultRiskPercent: Double = 1.0,
    val maxDailyLossAmount: Double = 300.0,
    val maxTradesPerDay: Int = 4,
    val maxConsecutiveLosses: Int = 3,
    val colorIndex: Int = 0,
    val isDefault: Boolean = false,
    val isArchived: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "trade_images",
    foreignKeys = [
        ForeignKey(
            entity = TradeEntity::class,
            parentColumns = ["id"],
            childColumns = ["tradeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("tradeId")]
)
data class TradeImageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tradeId: Long,
    val localPath: String,
    val phaseTag: String = "ENTRY", // HTF, ENTRY, MANAGEMENT, EXIT
    val caption: String = "",
    val displayOrder: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class TradeWithImages(
    @Embedded val trade: TradeEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "tradeId"
    )
    val images: List<TradeImageEntity>
)

@Entity(tableName = "playbooks")
data class PlaybookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val rulesCsv: String = "", // pipe-separated checklist items
    val preferredInstruments: String = "",
    val preferredSession: String = "LONDON",
    val active: Boolean = true
)

@Entity(
    tableName = "mistake_tags",
    indices = [Index(value = ["label"], unique = true)]
)
data class MistakeTagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val category: String = "Execution"
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // SESSION, CUSTOM_ALARM, PREP_NUDGE, REVIEW_NUDGE, PRICE_WATCHLIST, WEEKLY_DIGEST
    val title: String,
    val message: String = "",
    val instrument: String? = null,
    val targetPrice: Double? = null,
    val directionHint: String? = null, // ABOVE, BELOW
    val sessionKey: String? = null, // SYDNEY, TOKYO, LONDON, NEW_YORK
    val offsetMinutes: Int = 0, // e.g., -15 for 15 min pre-open
    val hour: Int = 8,
    val minute: Int = 0,
    val daysOfWeekCsv: String = "1,2,3,4,5", // ISO 1=Mon..7=Sun
    val checklistCsv: String = "",
    val enabled: Boolean = true,
    val requestCode: Int = 0
)

@Entity(tableName = "coach_threads")
data class CoachThreadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val provider: String,
    val modelId: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "coach_messages",
    foreignKeys = [
        ForeignKey(
            entity = CoachThreadEntity::class,
            parentColumns = ["id"],
            childColumns = ["threadId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("threadId")]
)
data class CoachMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val threadId: Long,
    val role: String, // user, assistant
    val content: String,
    val imagePath: String? = null,
    val contextSummary: String = "",
    val modelUsed: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "cached_models",
    primaryKeys = ["provider", "modelId"]
)
data class CachedModelEntity(
    val provider: String,
    val modelId: String,
    val displayName: String,
    val description: String = "",
    val contextLength: Int? = null,
    val promptPrice: String? = null,
    val completionPrice: String? = null,
    val supportsVision: Boolean = false,
    val isFree: Boolean = false,
    val fetchedAtMillis: Long = System.currentTimeMillis()
)
