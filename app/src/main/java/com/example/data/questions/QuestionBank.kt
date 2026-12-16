package com.example.data.questions

import com.example.model.GameMode
import com.example.model.GameMood
import com.example.model.GameQuestion
import java.time.LocalDate
import kotlin.math.abs

object QuestionBank {
    val allQuestions: List<GameQuestion> by lazy {
        mindReaderQuestions +
            realStuffQuestions +
            pickYourPersonQuestions +
            littleAdventuresQuestions +
            nextChapterQuestions
    }

    private val byId: Map<String, GameQuestion> by lazy {
        allQuestions.associateBy { it.id }
    }

    fun getById(id: String): GameQuestion? = byId[id]

    fun selectQuestionsForSession(
        mode: GameMode,
        mood: GameMood,
        totalRounds: Int,
        recentlyPlayedIds: Set<String> = emptySet()
    ): List<GameQuestion> {
        val targetCount = if (totalRounds <= 0) 40 else totalRounds.coerceIn(1, 50)

        val basePool = if (mode == GameMode.MIXED) {
            allQuestions
        } else {
            allQuestions.filter { it.mode == mode }
        }

        // Prefer unplayed questions first; fall back to full pool if exhausted
        val freshPool = basePool.filterNot { it.id in recentlyPlayedIds }
        val pool = if (freshPool.size >= targetCount) freshPool else {
            freshPool + basePool.filter { it.id in recentlyPlayedIds }.shuffled()
        }

        // Apply mood weighting
        val weighted = when (mood) {
            GameMood.PLAYFUL -> {
                val primary = pool.filter {
                    it.mode == GameMode.LITTLE_ADVENTURES ||
                        it.mode == GameMode.PICK_YOUR_PERSON ||
                        (it.mode == GameMode.MIND_READER && it.emotionalDepth == 1) ||
                        it.emotionalDepth == 1
                }.shuffled()
                val secondary = pool.filterNot { q -> primary.any { it.id == q.id } }.shuffled()
                primary + secondary
            }
            GameMood.HEART_TO_HEART -> {
                val primary = pool.filter {
                    it.mode == GameMode.REAL_STUFF ||
                        it.mode == GameMode.NEXT_CHAPTER ||
                        it.emotionalDepth >= 2
                }.shuffled()
                val secondary = pool.filterNot { q -> primary.any { it.id == q.id } }.shuffled()
                primary + secondary
            }
            GameMood.BALANCED -> {
                if (mode == GameMode.MIXED) {
                    // Interleave across all 5 modes evenly for a balanced date night
                    val buckets = listOf(
                        pool.filter { it.mode == GameMode.MIND_READER }.shuffled(),
                        pool.filter { it.mode == GameMode.PICK_YOUR_PERSON }.shuffled(),
                        pool.filter { it.mode == GameMode.REAL_STUFF }.shuffled(),
                        pool.filter { it.mode == GameMode.LITTLE_ADVENTURES }.shuffled(),
                        pool.filter { it.mode == GameMode.NEXT_CHAPTER }.shuffled()
                    )
                    interleaveBuckets(buckets)
                } else {
                    pool.shuffled()
                }
            }
        }

        return weighted.distinctBy { it.id }.take(targetCount)
    }

    private fun interleaveBuckets(buckets: List<List<GameQuestion>>): List<GameQuestion> {
        val result = mutableListOf<GameQuestion>()
        val maxLen = buckets.maxOfOrNull { it.size } ?: 0
        for (i in 0 until maxLen) {
            for (bucket in buckets) {
                if (i < bucket.size) {
                    result.add(bucket[i])
                }
            }
        }
        return result
    }

    private val dailyQuestionsPool = listOf(
        "What made you smile today?",
        "What is something you wish we could do together right now?",
        "What is one thing you appreciate about me today?",
        "What song or moment reminded you of me recently?",
        "What tiny win from today are you proud of?",
        "What are you looking forward to most the next time we hug?",
        "If I were sitting next to you right now, what would we be talking about?",
        "What is one gentle reminder you needed to hear today?",
        "What moment between us this week felt closest despite the distance?",
        "What kind of cozy date night should we plan for our next call?",
        "What is something new you learned or noticed today?",
        "How can I make tomorrow feel a tiny bit brighter for you?",
        "What memory of ours popped into your head unexpectedly lately?",
        "What is one thing you are grateful for in your life today?",
        "If we had an extra hour together tonight, how would you want to spend it?",
        "What quality of ours as a couple makes you feel most secure?",
        "What small detail about your day do you want to tell me first?",
        "What place do you want us to add to our future travel list?",
        "What comforted you most when today felt busy?",
        "What is one thing you hope stays exactly the same between us forever?",
        "What expression or laugh of mine do you miss seeing in person?",
        "What is a small act of kindness you noticed or gave today?",
        "What mood describes your heart today in one or two words?",
        "What future Sunday morning together sounds heavenly right now?",
        "What did you admire about how you handled today?",
        "What inside joke of ours still makes you smirk on cue?",
        "What dream or goal is quietly exciting you this week?",
        "What comforting sound or scent made today better?",
        "What compliment do you want to leave in my pocket for tomorrow?",
        "Why are we going to be so glad we stayed patient through this season?"
    )

    fun dailyQuestionForDate(dateId: String = todayDateId()): String {
        val index = abs(dateId.hashCode()) % dailyQuestionsPool.size
        return dailyQuestionsPool[index]
    }

    fun todayDateId(): String {
        val now = LocalDate.now()
        return "%04d-%02d-%02d".format(now.year, now.monthValue, now.dayOfMonth)
    }
}
