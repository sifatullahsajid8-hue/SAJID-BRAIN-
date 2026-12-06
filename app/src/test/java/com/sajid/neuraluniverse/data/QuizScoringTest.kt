package com.sajid.neuraluniverse.data

import org.junit.Assert.assertEquals
import org.junit.Test

class QuizScoringTest {
    private val sample = listOf(
        Question("test", "one", listOf("a", "b"), 1, ""),
        Question("test", "two", listOf("a", "b"), 0, "")
    )

    @Test
    fun scoresOnlyCorrectAnswersAndIgnoresUnansweredOrInvalidSelections() {
        assertEquals(1, calculateScore(listOf(1, -1), sample))
        assertEquals(1, calculateScore(listOf(1, 7), sample))
        assertEquals(0, calculateScore(listOf(0, 1), sample))
    }

    @Test
    fun onlyPairsAvailableAnswersWithQuestions() {
        assertEquals(1, calculateScore(listOf(1), sample))
    }
}
