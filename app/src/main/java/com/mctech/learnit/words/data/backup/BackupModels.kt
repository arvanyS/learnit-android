package com.mctech.learnit.words.data.backup

import kotlinx.serialization.Serializable

@Serializable
data class BackupFile(
    val format: String = FORMAT,
    val version: Int = 1,
    val exportedAt: Long = 0,
    val decks: List<BackupDeck> = emptyList(),
) {
    companion object {
        const val FORMAT = "leitner-calendar-backup"
    }
}

@Serializable
data class BackupDeck(
    val name: String,
    val emoji: String = "📚",
    val colorIndex: Int = 0,
    val boxCount: Int = 8,
    val startDay: Long? = null,
    val createdAt: Long = 0,
    val lastOpenedAt: Long = 0,
    val cards: List<BackupCard> = emptyList(),
    val stats: List<BackupStat> = emptyList(),
)

@Serializable
data class BackupCard(
    val front: String,
    val back: String,
    val box: Int = 1,
    val dueDay: Long? = null,
    val lastReviewedDay: Long? = null,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val createdAt: Long = 0,
    val oneWay: Boolean = false,
)

@Serializable
data class BackupStat(
    val day: Long,
    val correct: Int,
    val wrong: Int,
)
