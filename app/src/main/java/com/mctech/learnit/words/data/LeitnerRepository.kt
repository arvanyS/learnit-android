package com.mctech.learnit.words.data

import androidx.room.withTransaction
import com.mctech.learnit.words.domain.DayClock
import com.mctech.learnit.words.domain.Leitner
import com.mctech.learnit.words.domain.ParsedWord
import kotlinx.coroutines.flow.Flow

data class AddResult(val added: Int, val skipped: Int)

class LeitnerRepository(private val db: AppDatabase) {
    private val decks = db.deckDao()
    private val cards = db.cardDao()
    private val stats = db.statDao()

    fun observeDecks(today: Long): Flow<List<DeckWithStats>> = decks.observeDecksWithStats(today)

    fun observeDeck(id: Long): Flow<DeckEntity?> = decks.observeDeck(id)

    suspend fun getDeck(id: Long): DeckEntity? = decks.getDeck(id)

    suspend fun createDeck(name: String, emoji: String, colorIndex: Int): Long =
        decks.insert(
            DeckEntity(
                name = name,
                emoji = emoji,
                colorIndex = colorIndex,
                boxCount = Leitner.DEFAULT_BOX_COUNT,
                startDay = DayClock.today(),
                createdAt = System.currentTimeMillis(),
            )
        )

    suspend fun updateDeck(deck: DeckEntity) = decks.update(deck)

    suspend fun markDeckOpened(id: Long) = decks.markOpened(id, System.currentTimeMillis())

    suspend fun deleteDeck(id: Long) = db.withTransaction {
        stats.deleteForDeck(id)
        cards.deleteForDeck(id)
        decks.delete(id)
    }

    suspend fun addBox(deckId: Long) {
        val deck = decks.getDeck(deckId) ?: return
        if (deck.boxCount < Leitner.MAX_BOX_COUNT) decks.update(deck.copy(boxCount = deck.boxCount + 1))
    }

    /** Remove the empty last box. */
    suspend fun removeBox(deckId: Long): Boolean = db.withTransaction {
        val deck = decks.getDeck(deckId) ?: return@withTransaction false
        if (deck.boxCount <= 1) return@withTransaction false
        if (cards.countInBox(deckId, deck.boxCount) > 0) return@withTransaction false
        decks.update(deck.copy(boxCount = deck.boxCount - 1))
        true
    }

    fun observeBoxDue(deckId: Long): Flow<List<BoxDue>> = cards.observeBoxDue(deckId)

    fun observeBoxCounts(deckId: Long): Flow<List<BoxCount>> = cards.observeBoxCounts(deckId)

    fun observeCardsInBox(deckId: Long, box: Int): Flow<List<CardEntity>> = cards.observeCardsInBox(deckId, box)

    fun observeStats(deckId: Long, from: Long, to: Long): Flow<List<ReviewStatEntity>> =
        stats.observeRange(deckId, from, to)

    suspend fun getDueCards(deckId: Long, box: Int, today: Long): List<CardEntity> =
        cards.getDueCards(deckId, box, today).shuffled()

    /** New words go to Box 1. */
    suspend fun addWords(deckId: Long, words: List<ParsedWord>): AddResult = db.withTransaction {
        val existing = cards.getFronts(deckId).mapTo(HashSet()) { it.trim().lowercase() }
        val today = DayClock.today()
        val now = System.currentTimeMillis()
        var skipped = 0
        val toInsert = ArrayList<CardEntity>(words.size)
        words.forEachIndexed { i, w ->
            if (!existing.add(w.front.lowercase())) {
                skipped++
            } else {
                toInsert += CardEntity(
                    deckId = deckId,
                    front = w.front,
                    back = w.back,
                    oneWay = w.oneWay,
                    box = 1,
                    dueDay = today,
                    createdAt = now + i,
                )
            }
        }
        if (toInsert.isNotEmpty()) cards.insertAll(toInsert)
        AddResult(toInsert.size, skipped)
    }

    suspend fun updateCard(card: CardEntity) = cards.update(card)

    suspend fun deleteCard(id: Long) = cards.delete(id)

    /** Bulk delete, chunked. */
    suspend fun deleteCards(ids: Collection<Long>) {
        if (ids.isEmpty()) return
        db.withTransaction {
            ids.chunked(500).forEach { cards.deleteByIds(it) }
        }
    }

    suspend fun resetCard(card: CardEntity) =
        cards.update(card.copy(box = 1, dueDay = DayClock.today()))

    suspend fun applyAnswer(deckId: Long, card: CardEntity, correct: Boolean, today: Long) = db.withTransaction {
        val deck = decks.getDeck(deckId) ?: return@withTransaction
        val target = Leitner.targetBox(card.box, correct, deck.boxCount)
        cards.update(
            card.copy(
                box = target,
                dueDay = Leitner.dueDayAfterMove(target, today, deck.startDay),
                lastReviewedDay = today,
                correctCount = card.correctCount + if (correct) 1 else 0,
                wrongCount = card.wrongCount + if (correct) 0 else 1,
            )
        )
        stats.ensure(deckId, today)
        stats.increment(deckId, today, if (correct) 1 else 0, if (correct) 0 else 1)
    }

    /** Undo an answer. */
    suspend fun revertAnswer(original: CardEntity, correct: Boolean, today: Long) = db.withTransaction {
        cards.update(original)
        stats.increment(original.deckId, today, if (correct) -1 else 0, if (correct) 0 else -1)
    }
}
