package com.mctech.learnit.words.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DeckDao {
    @Query(
        """
        SELECT d.*,
            (SELECT COUNT(*) FROM cards c WHERE c.deckId = d.id) AS totalCards,
            (SELECT COUNT(*) FROM cards c WHERE c.deckId = d.id AND c.box = 0) AS learnedCards,
            (SELECT COUNT(*) FROM cards c WHERE c.deckId = d.id AND c.box > 0 AND c.dueDay <= :today) AS dueCards,
            (SELECT COALESCE(MAX(c.box), 0) FROM cards c WHERE c.deckId = d.id AND c.dueDay <= :today) AS topDueBox,
            (SELECT COALESCE(MAX(c.box), 0) FROM cards c WHERE c.deckId = d.id) AS topUsedBox
        FROM decks d
        ORDER BY MAX(d.lastOpenedAt, d.createdAt) DESC, d.id DESC
        """
    )
    fun observeDecksWithStats(today: Long): Flow<List<DeckWithStats>>

    @Query("SELECT * FROM decks WHERE id = :id")
    fun observeDeck(id: Long): Flow<DeckEntity?>

    @Query("SELECT * FROM decks WHERE id = :id")
    suspend fun getDeck(id: Long): DeckEntity?

    @Query("SELECT * FROM decks ORDER BY createdAt ASC")
    suspend fun getAllDecks(): List<DeckEntity>

    @Insert
    suspend fun insert(deck: DeckEntity): Long

    @Update
    suspend fun update(deck: DeckEntity)

    @Query("UPDATE decks SET lastOpenedAt = :time WHERE id = :id")
    suspend fun markOpened(id: Long, time: Long)

    @Query("DELETE FROM decks WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM decks")
    suspend fun deleteAll()
}

@Dao
interface CardDao {
    @Query("SELECT box, dueDay FROM cards WHERE deckId = :deckId AND box > 0")
    fun observeBoxDue(deckId: Long): Flow<List<BoxDue>>

    @Query("SELECT box, COUNT(*) AS count FROM cards WHERE deckId = :deckId GROUP BY box")
    fun observeBoxCounts(deckId: Long): Flow<List<BoxCount>>

    @Query("SELECT * FROM cards WHERE deckId = :deckId AND box = :box ORDER BY createdAt DESC, id DESC")
    fun observeCardsInBox(deckId: Long, box: Int): Flow<List<CardEntity>>

    @Query("SELECT * FROM cards WHERE deckId = :deckId AND box = :box AND dueDay <= :today")
    suspend fun getDueCards(deckId: Long, box: Int, today: Long): List<CardEntity>

    @Query("SELECT * FROM cards WHERE deckId = :deckId")
    suspend fun getCardsForDeck(deckId: Long): List<CardEntity>

    @Query("SELECT front FROM cards WHERE deckId = :deckId")
    suspend fun getFronts(deckId: Long): List<String>

    @Query("SELECT COUNT(*) FROM cards WHERE deckId = :deckId AND box = :box")
    suspend fun countInBox(deckId: Long, box: Int): Int

    @Insert
    suspend fun insertAll(cards: List<CardEntity>)

    @Update
    suspend fun update(card: CardEntity)

    @Query("DELETE FROM cards WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM cards WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("DELETE FROM cards WHERE deckId = :deckId")
    suspend fun deleteForDeck(deckId: Long)

    @Query("DELETE FROM cards")
    suspend fun deleteAll()
}

@Dao
interface StatDao {
    @Query("INSERT OR IGNORE INTO review_stats(deckId, day, correct, wrong) VALUES (:deckId, :day, 0, 0)")
    suspend fun ensure(deckId: Long, day: Long)

    @Query(
        """
        UPDATE review_stats
        SET correct = MAX(0, correct + :correct), wrong = MAX(0, wrong + :wrong)
        WHERE deckId = :deckId AND day = :day
        """
    )
    suspend fun increment(deckId: Long, day: Long, correct: Int, wrong: Int)

    @Query("SELECT * FROM review_stats WHERE deckId = :deckId AND day BETWEEN :from AND :to")
    fun observeRange(deckId: Long, from: Long, to: Long): Flow<List<ReviewStatEntity>>

    @Query("SELECT * FROM review_stats WHERE deckId = :deckId ORDER BY day ASC")
    suspend fun getForDeck(deckId: Long): List<ReviewStatEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(stats: List<ReviewStatEntity>)

    @Query("DELETE FROM review_stats WHERE deckId = :deckId")
    suspend fun deleteForDeck(deckId: Long)

    @Query("DELETE FROM review_stats")
    suspend fun deleteAll()
}
