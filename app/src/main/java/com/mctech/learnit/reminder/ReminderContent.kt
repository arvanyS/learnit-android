package com.mctech.learnit.reminder

import com.mctech.learnit.knowledges.data.Category
import com.mctech.learnit.knowledges.data.DayItem
import com.mctech.learnit.knowledges.data.NO_CATEGORY_COLOR
import com.mctech.learnit.ui.theme.boxColor
import com.mctech.learnit.ui.theme.deckColor
import com.mctech.learnit.ui.theme.toStored
import com.mctech.learnit.words.data.DeckWithStats

/** One category or deck line. */
data class ReminderRow(
    val emoji: String,
    val name: String,
    val color: Long,
    val detail: String,
    val pill: String,
    val pillColor: Long,
    /** Short form for the collapsed view. */
    val short: String,
)

data class ReminderContent(val title: String, val rows: List<ReminderRow>) {
    val summary: String get() = rows.joinToString("  ·  ") { it.short }
}

private fun count(n: Int, word: String) = "$n ${if (n == 1) word else "${word}s"}"

/** Null when nothing is open. */
fun knowledgesReminder(pending: List<DayItem>, categories: List<Category>): ReminderContent? {
    if (pending.isEmpty()) return null
    val byId = categories.associateBy { it.id }
    val groups = pending.groupBy { byId[it.categoryId] }
    val rows = (categories + null).mapNotNull { c ->
        val items = groups[c] ?: return@mapNotNull null
        val reviews = items.count { it.isReviewLike }
        val new = items.size - reviews
        val emoji = c?.emoji ?: "🏷️"
        val name = c?.name ?: "Uncategorized"
        val color = c?.color ?: NO_CATEGORY_COLOR
        ReminderRow(
            emoji = emoji, name = name, color = color,
            detail = if (reviews > 0 && new > 0) "+$new new" else "",
            pill = if (reviews > 0) count(reviews, "review") else "$new new",
            pillColor = color,
            short = "$emoji $name ${items.size}",
        )
    }
    val reviews = pending.count { it.isReviewLike }
    val new = pending.size - reviews
    val title = when {
        reviews == 0 -> "${count(new, "new set")} to learn today"
        new == 0 -> "${count(reviews, "review")} waiting today"
        else -> "${count(reviews, "review")} and $new new today"
    }
    return ReminderContent(title, rows)
}

/** Null when nothing is due. */
fun wordsReminder(decks: List<DeckWithStats>): ReminderContent? {
    val due = decks.filter { it.dueCards > 0 }.sortedByDescending { it.dueCards }
    if (due.isEmpty()) return null
    val rows = due.map {
        ReminderRow(
            emoji = it.deck.emoji, name = it.deck.name, color = deckColor(it.deck.colorIndex),
            detail = "${it.dueCards} due",
            pill = "Box ${it.topDueBox}",
            pillColor = boxColor(it.topDueBox).toStored(),
            short = "${it.deck.emoji} ${it.deck.name} ${it.dueCards}",
        )
    }
    return ReminderContent("${count(due.sumOf { it.dueCards }, "word")} due today", rows)
}
