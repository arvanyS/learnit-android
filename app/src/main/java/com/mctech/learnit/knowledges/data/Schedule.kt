package com.mctech.learnit.knowledges.data

import java.time.LocalDate

enum class ItemKind { LEARN, REVIEW, MANUAL }
enum class Status { PENDING, DONE, FAILED }

/** One mark on one day. */
data class DayItem(
    val setId: Int,
    val kind: ItemKind,
    val name: String,
    val color: Long,
    val categoryId: Int?,
    val date: LocalDate,
    /** 0 = learn/manual, 1..steps = review. */
    val step: Int,
    /** Reviews in this set's round. */
    val steps: Int,
    /** Round number, 1-based. */
    val round: Int,
    /** Active round. */
    val current: Boolean,
    val status: Status,
    /** Marked automatically. */
    val auto: Boolean = false,
) {
    val key: String get() = if (kind == ItemKind.MANUAL) "m$setId" else "s$setId-$date"
    val offset: Int? get() = if (kind == ItemKind.REVIEW) Schedule.offset(step) else null
    val isReviewLike: Boolean get() = kind != ItemKind.LEARN
    val isLastReview: Boolean get() = kind == ItemKind.REVIEW && step == steps
}

data class Stats(
    val sets: Int,
    val mastered: Int,
    val remembered: Int,
    val forgotten: Int,
    val streak: Int,
) {
    val recall: Int? get() = (remembered + forgotten).takeIf { it > 0 }?.let { remembered * 100 / it }
}

object Schedule {
    /** Standard review offsets in days. */
    val BASE_OFFSETS = intArrayOf(1, 3, 7, 15, 30, 60, 120, 240)
    val DEFAULT_REVIEWS: Int get() = BASE_OFFSETS.size
    /** Max reviews; extra gaps double. */
    const val MAX_REVIEWS = 12

    fun clampReviews(n: Int): Int = n.coerceIn(DEFAULT_REVIEWS, MAX_REVIEWS)

    /** Day offset of review [step]. */
    fun offset(step: Int): Int =
        if (step <= BASE_OFFSETS.size) BASE_OFFSETS[step - 1]
        else BASE_OFFSETS.last() shl (step - BASE_OFFSETS.size)

    fun offsets(count: Int): List<Int> = (1..clampReviews(count)).map(::offset)

    fun parse(s: String?): LocalDate? = s?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    private fun status(r: Int?): Status = when (r) {
        RESULT_OK, RESULT_AUTO -> Status.DONE
        RESULT_FAIL -> Status.FAILED
        else -> Status.PENDING
    }

    private fun isOk(r: Int?): Boolean = status(r) == Status.DONE

    val itemOrder: Comparator<DayItem> = compareBy({ it.kind.ordinal }, { it.step }, { it.name.lowercase() })

    /** All marks of a set. */
    fun marks(set: StudySet): List<DayItem> {
        val offsets = offsets(set.reviewCount)
        val out = ArrayList<DayItem>(offsets.size + 1)
        fun add(date: LocalDate, kind: ItemKind, step: Int, round: Int, current: Boolean) {
            val result = set.results[date.toString()]
            out += DayItem(
                setId = set.id, kind = kind, name = set.name, color = set.color,
                categoryId = set.categoryId, date = date, step = step, steps = offsets.size, round = round,
                current = current, status = status(result), auto = result == RESULT_AUTO,
            )
        }
        set.pastCycles.forEachIndexed { i, pc ->
            val start = parse(pc.start) ?: return@forEachIndexed
            val end = parse(pc.end) ?: return@forEachIndexed
            if (i == 0 && !start.isAfter(end)) add(start, ItemKind.LEARN, 0, 1, false)
            offsets.forEachIndexed { k, off ->
                val d = start.plusDays(off.toLong())
                if (!d.isAfter(end)) add(d, ItemKind.REVIEW, k + 1, i + 1, false)
            }
        }
        val start = parse(set.currentStart) ?: return out
        val round = set.round
        if (set.pastCycles.isEmpty()) add(start, ItemKind.LEARN, 0, 1, true)
        offsets.forEachIndexed { k, off ->
            add(start.plusDays(off.toLong()), ItemKind.REVIEW, k + 1, round, true)
        }
        return out
    }

    fun manualItem(r: ManualReview): DayItem? {
        val d = parse(r.date) ?: return null
        return DayItem(
            setId = r.id, kind = ItemKind.MANUAL, name = r.name, color = r.color,
            categoryId = r.categoryId, date = d, step = 0, steps = 0, round = 1, current = true,
            status = status(r.result), auto = r.result == RESULT_AUTO,
        )
    }

    /** date -> items. */
    fun buildIndex(data: AppData): Map<LocalDate, List<DayItem>> {
        val map = HashMap<LocalDate, MutableList<DayItem>>()
        for (set in data.sets) for (m in marks(set)) map.getOrPut(m.date) { ArrayList(4) } += m
        for (r in data.manualReviews) manualItem(r)?.let { map.getOrPut(it.date) { ArrayList(4) } += it }
        for (list in map.values) list.sortWith(itemOrder)
        return map
    }

    /** Marks missed reviews as remembered. */
    fun settleMissed(data: AppData, today: LocalDate): AppData {
        val since = parse(data.trackSince) ?: today
        fun missed(m: DayItem) = m.isReviewLike && m.status == Status.PENDING &&
            m.date.isBefore(today) && !m.date.isBefore(since)
        return data.copy(
            sets = data.sets.map { set ->
                val open = marks(set).filter(::missed)
                if (open.isEmpty()) set
                else set.copy(results = set.results + open.associate { it.date.toString() to RESULT_AUTO })
            },
            manualReviews = data.manualReviews.map { r ->
                if (manualItem(r)?.let(::missed) == true) r.copy(result = RESULT_AUTO) else r
            },
        )
    }

    fun isMastered(set: StudySet): Boolean {
        val start = parse(set.currentStart) ?: return false
        return isOk(set.results[start.plusDays(offsets(set.reviewCount).last().toLong()).toString()])
    }

    /** Reviews remembered this round. */
    fun doneInRound(set: StudySet): Int {
        val start = parse(set.currentStart) ?: return 0
        return offsets(set.reviewCount).count { isOk(set.results[start.plusDays(it.toLong()).toString()]) }
    }

    /** Next review to do. */
    fun nextDue(set: StudySet, today: LocalDate): DayItem? =
        marks(set).firstOrNull {
            it.current && it.kind == ItemKind.REVIEW && it.status == Status.PENDING && !it.date.isBefore(today)
        }

    /** Open items of a day. */
    fun pending(index: Map<LocalDate, List<DayItem>>, day: LocalDate): List<DayItem> =
        index[day].orEmpty().filter { it.current && it.status == Status.PENDING }

    fun stats(data: AppData, index: Map<LocalDate, List<DayItem>>, today: LocalDate): Stats {
        var ok = 0
        var fail = 0
        for (list in index.values) for (it in list) {
            if (!it.isReviewLike || it.auto) continue
            when (it.status) {
                Status.DONE -> ok++
                Status.FAILED -> fail++
                Status.PENDING -> Unit
            }
        }
        // Streak of days marked by hand.
        val since = parse(data.trackSince) ?: today
        var streak = 0
        var d = today
        var guard = 0
        while (!d.isBefore(since) && guard < 4000) {
            val due = index[d].orEmpty().filter { it.isReviewLike }
            if (due.isNotEmpty()) {
                if (due.all { it.status != Status.PENDING && !it.auto }) streak++
                else if (d != today) break
            }
            d = d.minusDays(1)
            guard++
        }
        return Stats(
            sets = data.sets.size,
            mastered = data.sets.count { isMastered(it) },
            remembered = ok,
            forgotten = fail,
            streak = streak,
        )
    }
}
