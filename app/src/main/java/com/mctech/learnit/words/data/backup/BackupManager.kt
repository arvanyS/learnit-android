package com.mctech.learnit.words.data.backup

import androidx.room.withTransaction
import com.mctech.learnit.words.data.AppDatabase
import com.mctech.learnit.words.data.CardEntity
import com.mctech.learnit.words.data.DeckEntity
import com.mctech.learnit.words.data.ReviewStatEntity
import com.mctech.learnit.words.domain.DayClock
import com.mctech.learnit.words.domain.Leitner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class BackupSummary(val decks: Int, val cards: Int)

/** Words backup. */
class BackupManager(private val db: AppDatabase) {
    fun summary(b: BackupFile) = BackupSummary(b.decks.size, b.decks.sumOf { it.cards.size })

    /** All Words data. */
    suspend fun snapshot(): BackupFile = withContext(Dispatchers.IO) {
        val decks = db.deckDao().getAllDecks()
        BackupFile(
            exportedAt = System.currentTimeMillis(),
            decks = decks.map { d ->
                val cards = db.cardDao().getCardsForDeck(d.id)
                BackupDeck(
                    name = d.name,
                    emoji = d.emoji,
                    colorIndex = d.colorIndex,
                    boxCount = d.boxCount,
                    startDay = d.startDay,
                    createdAt = d.createdAt,
                    lastOpenedAt = d.lastOpenedAt,
                    cards = cards.map { c ->
                        BackupCard(
                            front = c.front,
                            back = c.back,
                            box = c.box,
                            dueDay = c.dueDay,
                            lastReviewedDay = c.lastReviewedDay,
                            correctCount = c.correctCount,
                            wrongCount = c.wrongCount,
                            createdAt = c.createdAt,
                            oneWay = c.oneWay,
                        )
                    },
                    stats = db.statDao().getForDeck(d.id).map { BackupStat(it.day, it.correct, it.wrong) },
                )
            },
        )
    }

    /** Replaces all Words data. */
    suspend fun restore(backup: BackupFile): BackupSummary = withContext(Dispatchers.IO) {
        val today = DayClock.today()
        val now = System.currentTimeMillis()
        var deckCount = 0
        var cardCount = 0
        val deckDao = db.deckDao()
        val cardDao = db.cardDao()
        val statDao = db.statDao()

        db.withTransaction {
            statDao.deleteAll()
            cardDao.deleteAll()
            deckDao.deleteAll()

            for (bd in backup.decks) {
                val name = bd.name.trim()
                if (name.isEmpty()) continue
                val maxCardBox = bd.cards.maxOfOrNull { it.box } ?: 0
                val boxCount = maxOf(bd.boxCount, maxCardBox).coerceIn(1, Leitner.MAX_BOX_COUNT)
                val deckId = deckDao.insert(
                    DeckEntity(
                        name = name,
                        emoji = bd.emoji.ifBlank { "📚" },
                        colorIndex = bd.colorIndex,
                        boxCount = boxCount,
                        startDay = bd.startDay ?: today,
                        createdAt = if (bd.createdAt > 0) bd.createdAt else now,
                        lastOpenedAt = bd.lastOpenedAt,
                    )
                )
                deckCount++

                val fronts = HashSet<String>()
                val cards = bd.cards.mapNotNull { bc ->
                    val front = bc.front.trim()
                    val back = bc.back.trim()
                    if (front.isEmpty() || back.isEmpty() || !fronts.add(front.lowercase())) return@mapNotNull null
                    val box = bc.box.coerceIn(Leitner.LEARNED, boxCount)
                    CardEntity(
                        deckId = deckId,
                        front = front,
                        back = back,
                        box = box,
                        dueDay = if (box == Leitner.LEARNED) 0L else (bc.dueDay ?: today),
                        lastReviewedDay = bc.lastReviewedDay,
                        correctCount = bc.correctCount.coerceAtLeast(0),
                        wrongCount = bc.wrongCount.coerceAtLeast(0),
                        createdAt = if (bc.createdAt > 0) bc.createdAt else now,
                        oneWay = bc.oneWay,
                    )
                }
                if (cards.isNotEmpty()) cardDao.insertAll(cards)
                cardCount += cards.size

                if (bd.stats.isNotEmpty()) {
                    statDao.insertAll(bd.stats.map { ReviewStatEntity(deckId, it.day, it.correct, it.wrong) })
                }
            }
        }
        BackupSummary(deckCount, cardCount)
    }
}
