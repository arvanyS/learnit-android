package com.mctech.learnit.words.data

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Deck (language or topic). */
@Entity(tableName = "decks")
data class DeckEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val emoji: String,
    /** Preset index, or ARGB when negative. */
    val colorIndex: Int,
    val boxCount: Int,
    /** Box schedule anchor day. */
    val startDay: Long,
    val createdAt: Long,
    /** Last opened time; 0 = never. */
    @ColumnInfo(defaultValue = "0") val lastOpenedAt: Long = 0,
)

/** Word card; box 0 = learned. */
@Entity(
    tableName = "cards",
    foreignKeys = [
        ForeignKey(
            entity = DeckEntity::class,
            parentColumns = ["id"],
            childColumns = ["deckId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("deckId"), Index(value = ["deckId", "box", "dueDay"])],
)
data class CardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deckId: Long,
    val front: String,
    val back: String,
    val box: Int,
    val dueDay: Long,
    val lastReviewedDay: Long? = null,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val createdAt: Long,
    /** Ask only word → meaning. */
    @ColumnInfo(defaultValue = "0") val oneWay: Boolean = false,
)

/** Answers per day. */
@Entity(
    tableName = "review_stats",
    primaryKeys = ["deckId", "day"],
    foreignKeys = [
        ForeignKey(
            entity = DeckEntity::class,
            parentColumns = ["id"],
            childColumns = ["deckId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
)
data class ReviewStatEntity(
    val deckId: Long,
    val day: Long,
    val correct: Int,
    val wrong: Int,
)

data class BoxDue(val box: Int, val dueDay: Long)

data class BoxCount(val box: Int, val count: Int)

data class DeckWithStats(
    @Embedded val deck: DeckEntity,
    val totalCards: Int,
    val learnedCards: Int,
    val dueCards: Int,
    /** Highest box due today; 0 = none. */
    val topDueBox: Int,
    /** Highest box with words. */
    val topUsedBox: Int,
)
