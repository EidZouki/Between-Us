package com.example

import com.example.data.questions.QuestionBank
import com.example.model.AnswerType
import com.example.model.GameMode
import com.example.model.GameMood
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuestionBankTest {

    @Test
    fun `question bank has at least 320 unique non-empty prompts`() {
        val all = QuestionBank.allQuestions
        assertTrue("Expected >= 320 questions, found ${all.size}", all.size >= 320)
        val distinctIds = all.map { it.id }.toSet()
        assertEquals("Question IDs must be unique", all.size, distinctIds.size)
        assertTrue(all.all { it.id.isNotBlank() && it.text.isNotBlank() && it.category.isNotBlank() })
    }

    @Test
    fun `each game mode meets minimum prompt volume and structural constraints`() {
        val byMode = QuestionBank.allQuestions.groupBy { it.mode }

        val mindReader = byMode[GameMode.MIND_READER].orEmpty()
        assertTrue(mindReader.size >= 60)
        assertTrue(mindReader.all { it.answerType == AnswerType.TEXT })

        val realStuff = byMode[GameMode.REAL_STUFF].orEmpty()
        assertTrue(realStuff.size >= 60)
        assertTrue(realStuff.any { it.emotionalDepth == 1 })
        assertTrue(realStuff.any { it.emotionalDepth == 2 })
        assertTrue(realStuff.any { it.emotionalDepth == 3 })

        val pickYourPerson = byMode[GameMode.PICK_YOUR_PERSON].orEmpty()
        assertTrue(pickYourPerson.size >= 80)
        assertTrue(pickYourPerson.all {
            it.answerType == AnswerType.MULTIPLE_CHOICE &&
                it.options.size == 2 &&
                it.options[0].isNotBlank() &&
                it.options[1].isNotBlank() &&
                it.options[0] != it.options[1]
        })

        val adventures = byMode[GameMode.LITTLE_ADVENTURES].orEmpty()
        assertTrue(adventures.size >= 60)
        assertTrue(adventures.all {
            it.answerType == AnswerType.CHALLENGE &&
                it.title.isNotBlank() &&
                (it.timerSeconds == null || it.timerSeconds > 0)
        })

        val nextChapter = byMode[GameMode.NEXT_CHAPTER].orEmpty()
        assertTrue(nextChapter.size >= 60)
        assertTrue(nextChapter.all { it.answerType == AnswerType.TEXT })
    }

    @Test
    fun `session selection avoids recently played questions and respects length`() {
        val firstRun = QuestionBank.selectQuestionsForSession(
            mode = GameMode.MIND_READER,
            mood = GameMood.BALANCED,
            totalRounds = 20,
            recentlyPlayedIds = emptySet()
        )
        assertEquals(20, firstRun.size)
        assertTrue(firstRun.all { it.mode == GameMode.MIND_READER })

        val playedIds = firstRun.map { it.id }.toSet()
        val secondRun = QuestionBank.selectQuestionsForSession(
            mode = GameMode.MIND_READER,
            mood = GameMood.BALANCED,
            totalRounds = 20,
            recentlyPlayedIds = playedIds
        )
        assertEquals(20, secondRun.size)
        assertTrue("Second run should avoid previously played IDs", secondRun.none { it.id in playedIds })
    }

    @Test
    fun `mixed balanced session includes multiple modes`() {
        val mixed = QuestionBank.selectQuestionsForSession(
            mode = GameMode.MIXED,
            mood = GameMood.BALANCED,
            totalRounds = 10
        )
        assertEquals(10, mixed.size)
        val distinctModes = mixed.map { it.mode }.toSet()
        assertEquals(5, distinctModes.size)
    }

    @Test
    fun `daily question selection is deterministic for a date`() {
        val q1 = QuestionBank.dailyQuestionForDate("2026-11-20")
        val q2 = QuestionBank.dailyQuestionForDate("2026-11-20")
        assertEquals(q1, q2)
        assertTrue(q1.isNotBlank())
    }
}
