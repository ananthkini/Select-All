package com.ccpquiz.app

import android.content.Context
import org.json.JSONObject

/** The four domains of the AWS Certified Cloud Practitioner (CLF-C02) exam guide. */
enum class Domain(val code: String, val title: String, val weight: Int) {
    CLOUD_CONCEPTS("C", "Cloud Concepts", 24),
    SECURITY("S", "Security & Compliance", 30),
    TECHNOLOGY("T", "Cloud Technology & Services", 34),
    BILLING("B", "Billing, Pricing & Support", 12);

    companion object {
        fun fromCode(code: String): Domain =
            values().firstOrNull { it.code == code } ?: TECHNOLOGY
    }
}

class Option(val text: String, val correct: Boolean, val explanation: String)

class Question(
    val domain: Domain,
    val text: String,
    val options: List<Option>
) {
    val answerCount: Int get() = options.count { it.correct }
    val isMulti: Boolean get() = answerCount > 1

    /** Returns a copy with the options in random order (explanations travel with them). */
    fun shuffled(): Question = Question(domain, text, options.shuffled())
}

class QuestionSet(val id: Int, val title: String, val description: String, val questions: List<Question>)

object QuestionBank {
    private const val FILE_COUNT = 4
    private var cache: List<QuestionSet>? = null

    fun sets(context: Context): List<QuestionSet> {
        cache?.let { return it }
        val loaded = (1..FILE_COUNT).map { load(context, it) }
        cache = loaded
        return loaded
    }

    private fun load(context: Context, id: Int): QuestionSet {
        val raw = context.assets.open("set$id.json").bufferedReader().use { it.readText() }
        val root = JSONObject(raw)
        val arr = root.getJSONArray("questions")
        val questions = (0 until arr.length()).map { i ->
            val q = arr.getJSONObject(i)
            val opts = q.getJSONArray("o")
            val expl = q.getJSONArray("e")
            val ans = q.getJSONArray("a")
            val correct = (0 until ans.length()).map { ans.getInt(it) }.toSet()
            Question(
                domain = Domain.fromCode(q.getString("d")),
                text = q.getString("q"),
                options = (0 until opts.length()).map { j ->
                    Option(opts.getString(j), j in correct, expl.getString(j))
                }
            )
        }
        return QuestionSet(id, root.getString("title"), root.optString("description"), questions)
    }
}

/** In-memory state of the quiz currently being taken or reviewed. */
class QuizSession(
    val setId: Int,
    val title: String,
    val questions: List<Question>
) {
    /** Options picked by the user per question, in the order they were tapped. */
    val selections: List<MutableList<Int>> = questions.map { mutableListOf<Int>() }
    var current = 0

    fun isAnswered(i: Int) = selections[i].size >= questions[i].answerCount

    fun isCorrect(i: Int): Boolean {
        val q = questions[i]
        val picked = selections[i].toSet()
        val right = q.options.indices.filter { q.options[it].correct }.toSet()
        return isAnswered(i) && picked == right
    }

    val answeredCount get() = questions.indices.count { isAnswered(it) }
    val correctCount get() = questions.indices.count { isCorrect(it) }

    companion object {
        var active: QuizSession? = null
        const val MOCK_ID = 0
        const val MOCK_SIZE = 65
        const val PASS_PERCENT = 70

        fun forSet(set: QuestionSet) =
            QuizSession(set.id, set.title, set.questions.map { it.shuffled() })

        /** A 65-question mock drawn from all sets using the exam's domain weightings. */
        fun mock(sets: List<QuestionSet>): QuizSession {
            val all = sets.flatMap { it.questions }
            val picked = mutableListOf<Question>()
            Domain.values().forEach { d ->
                val n = Math.round(MOCK_SIZE * d.weight / 100.0).toInt()
                picked += all.filter { it.domain == d }.shuffled().take(n)
            }
            while (picked.size < MOCK_SIZE) picked += (all - picked.toSet()).random()
            return QuizSession(MOCK_ID, "Full Mock Exam", picked.take(MOCK_SIZE).shuffled().map { it.shuffled() })
        }
    }
}

object Scores {
    private const val PREFS = "scores"
    fun best(context: Context, setId: Int): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("best_$setId", -1)

    fun attempts(context: Context, setId: Int): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("attempts_$setId", 0)

    fun record(context: Context, setId: Int, percent: Int) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val best = p.getInt("best_$setId", -1)
        p.edit()
            .putInt("best_$setId", maxOf(best, percent))
            .putInt("attempts_$setId", p.getInt("attempts_$setId", 0) + 1)
            .apply()
    }
}
