package com.mctech.learnit.words.domain

import com.mctech.learnit.words.data.BoxDue

data class DueBox(val box: Int, val count: Int)

/** Due days per box. */
class DueIndex private constructor(
    val startDay: Long,
    private val boxes: IntArray,
    private val dues: Array<LongArray>,
) {
    val totalActive: Int = dues.sumOf { it.size }

    fun countIn(box: Int): Int {
        val i = boxes.indexOf(box)
        return if (i < 0) 0 else dues[i].size
    }

    fun dueOn(box: Int, day: Long): Int {
        val i = boxes.indexOf(box)
        return if (i < 0) 0 else countUpTo(dues[i], day)
    }

    fun minDue(box: Int): Long? {
        val i = boxes.indexOf(box)
        return if (i < 0 || dues[i].isEmpty()) null else dues[i][0]
    }

    /** Boxes due on [day]. */
    fun dueBoxesOn(day: Long, today: Long): List<DueBox> {
        if (day < today) return emptyList()
        val out = ArrayList<DueBox>(boxes.size)
        for (i in boxes.indices) {
            val box = boxes[i]
            if (day > today && !Leitner.isScheduled(box, day, startDay)) continue
            val count = countUpTo(dues[i], day)
            if (count > 0) out += DueBox(box, count)
        }
        return out
    }

    private fun countUpTo(arr: LongArray, day: Long): Int {
        var lo = 0
        var hi = arr.size
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (arr[mid] <= day) lo = mid + 1 else hi = mid
        }
        return lo
    }

    companion object {
        fun build(startDay: Long, items: List<BoxDue>): DueIndex {
            val grouped = items.groupBy({ it.box }, { it.dueDay })
            val keys = grouped.keys.sorted()
            return DueIndex(
                startDay = startDay,
                boxes = keys.toIntArray(),
                dues = Array(keys.size) { i -> grouped.getValue(keys[i]).toLongArray().also { it.sort() } },
            )
        }
    }
}
