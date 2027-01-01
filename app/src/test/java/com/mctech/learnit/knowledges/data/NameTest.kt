package com.mctech.learnit.knowledges.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NameTest {
    private val data = AppData(
        sets = listOf(StudySet(1, "German verbs", 0, "2027-01-01")),
        manualReviews = listOf(ManualReview(2, "Mock exam", 0, "2027-01-01")),
    )

    @Test
    fun sameNameIsTakenIgnoringCaseAndSpaces() {
        assertTrue(data.isNameTaken(" german VERBS ", null))
        assertTrue(data.isNameTaken("Mock exam", null))
        assertFalse(data.isNameTaken("German verbs 2", null))
    }

    @Test
    fun itemDoesNotBlockItself() {
        assertFalse(data.isNameTaken("German verbs", 1))
        assertTrue(data.isNameTaken("German verbs", 2))
    }
}
