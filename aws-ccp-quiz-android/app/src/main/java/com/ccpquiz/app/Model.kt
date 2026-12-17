package com.ccpquiz.app

import android.content.Context
import android.graphics.Color
import org.json.JSONObject

/** One exam domain of a topic, e.g. "Security & Compliance", weighted as a percentage of the exam. */
class Domain(val code: String, val title: String, val weight: Int)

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

/** Optional scaled score shown on the results screen, e.g. AWS reports 100–1000 with 700 to pass. */
class ScaledScore(val min: Int, val max: Int, val pass: Int) {
    fun of(correct: Int, total: Int) = min + (max - min) * correct / total
}

/**
 * A certification topic. Each topic lives in its own folder, assets/topics/<id>/,
 * holding a topic.json (metadata and domains) and one or more set<N>.json papers.
 */
class Topic(
    val id: String,
    val order: Int,
    val title: String,
    val short: String,
    val exam: String,
    val description: String,
    val accent: Int,
    val passPercent: Int,
    val mockSize: Int,
    val scaledScore: ScaledScore?,
    val domains: List<Domain>,
    val sets: List<QuestionSet>
) {
    val questionCount get() = sets.sumOf { it.questions.size }
    fun set(id: Int) = sets.first { it.id == id }
}

object QuestionBank {
    private const val ROOT = "topics"
    private var cache: List<Topic>? = null

    fun topics(context: Context): List<Topic> {
        cache?.let { return it }
        val loaded = topicIds(context)
            .filter { exists(context, "$ROOT/$it/topic.json") }
            .map { loadTopic(context, it) }
            .sortedWith(compareBy({ it.order }, { it.title }))
        cache = loaded
        return loaded
    }

    fun topic(context: Context, id: String): Topic? = topics(context).firstOrNull { it.id == id }

    /** Topic folder names: from topics/index.json if present, otherwise by listing the folder. */
    private fun topicIds(context: Context): List<String> {
        if (exists(context, "$ROOT/index.json")) {
            val arr = JSONObject(read(context, "$ROOT/index.json")).getJSONArray("topics")
            return (0 until arr.length()).map { arr.getString(it) }
        }
        return context.assets.list(ROOT).orEmpty().toList()
    }

    private fun exists(context: Context, path: String) =
        runCatching { context.assets.open(path).close() }.isSuccess

    private fun read(context: Context, path: String) =
        context.assets.open(path).bufferedReader().use { it.readText() }

    private fun loadTopic(context: Context, id: String): Topic {
        val meta = JSONObject(read(context, "$ROOT/$id/topic.json"))
        val domArr = meta.getJSONArray("domains")
        val domains = (0 until domArr.length()).map {
            val d = domArr.getJSONObject(it)
            Domain(d.getString("code"), d.getString("title"), d.getInt("weight"))
        }
        // Papers are set1.json, set2.json, ... numbered without gaps.
        val sets = generateSequence(1) { it + 1 }
            .takeWhile { exists(context, "$ROOT/$id/set$it.json") }
            .map { n -> loadSet(context, "$ROOT/$id/set$n.json", n, domains) }
            .toList()
        val scaled = meta.optJSONObject("scaledScore")?.let {
            ScaledScore(it.getInt("min"), it.getInt("max"), it.getInt("pass"))
        }
        val title = meta.getString("title")
        return Topic(
            id = id,
            order = meta.optInt("order", 100),
            title = title,
            short = meta.optString("short", title.take(3)),
            exam = meta.optString("exam"),
            description = meta.optString("description"),
            accent = runCatching { Color.parseColor(meta.optString("accent")) }.getOrDefault(Palette.ORANGE),
            passPercent = meta.optInt("passPercent", 70),
            mockSize = meta.optInt("mockSize", 0),
            scaledScore = scaled,
            domains = domains,
            sets = sets
        )
    }

    private fun loadSet(context: Context, path: String, id: Int, domains: List<Domain>): QuestionSet {
        val root = JSONObject(read(context, path))
        val arr = root.getJSONArray("questions")
        val byCode = domains.associateBy { it.code }
        val questions = (0 until arr.length()).map { i ->
            val q = arr.getJSONObject(i)
            val opts = q.getJSONArray("o")
            val expl = q.getJSONArray("e")
            val ans = q.getJSONArray("a")
            val correct = (0 until ans.length()).map { ans.getInt(it) }.toSet()
            val code = q.getString("d")
            Question(
                domain = byCode[code] ?: Domain(code, code, 0),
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
    val topic: Topic,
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

        fun forSet(topic: Topic, set: QuestionSet) =
            QuizSession(topic, set.id, set.title, set.questions.map { it.shuffled() })

        /** A mock exam drawn from all of a topic's papers using its domain weightings. */
        fun mock(topic: Topic): QuizSession {
            val all = topic.sets.flatMap { it.questions }
            val size = minOf(topic.mockSize, all.size)
            val picked = mutableListOf<Question>()
            topic.domains.forEach { d ->
                val n = Math.round(size * d.weight / 100.0).toInt()
                picked += all.filter { it.domain === d }.shuffled().take(n)
            }
            if (picked.size < size) picked += (all - picked.toSet()).shuffled().take(size - picked.size)
            return QuizSession(topic, MOCK_ID, "Full Mock Exam", picked.take(size).shuffled().map { it.shuffled() })
        }

        fun retake(old: QuizSession) =
            if (old.setId == MOCK_ID) mock(old.topic) else forSet(old.topic, old.topic.set(old.setId))
    }
}

object Scores {
    private const val PREFS = "scores"
    /** Version 1.x only had the AWS topic and stored its scores without a topic id. */
    private const val LEGACY_TOPIC = "aws-ccp"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).also { migrate(it) }

    private fun migrate(p: android.content.SharedPreferences) {
        if (p.getBoolean("migrated_v2", false)) return
        val e = p.edit()
        p.all.forEach { (k, v) ->
            val m = Regex("""(best|attempts)_(\d+)""").matchEntire(k)
            if (m != null && v is Int) {
                e.putInt("${m.groupValues[1]}_${LEGACY_TOPIC}_${m.groupValues[2]}", v)
                e.remove(k)
            }
        }
        e.putBoolean("migrated_v2", true).apply()
    }

    fun best(context: Context, topic: String, setId: Int): Int =
        prefs(context).getInt("best_${topic}_$setId", -1)

    fun attempts(context: Context, topic: String, setId: Int): Int =
        prefs(context).getInt("attempts_${topic}_$setId", 0)

    fun record(context: Context, topic: String, setId: Int, percent: Int) {
        val p = prefs(context)
        p.edit()
            .putInt("best_${topic}_$setId", maxOf(p.getInt("best_${topic}_$setId", -1), percent))
            .putInt("attempts_${topic}_$setId", p.getInt("attempts_${topic}_$setId", 0) + 1)
            .apply()
    }

    /** Number of a topic's papers (including the mock) attempted at least once. */
    fun attemptedPapers(context: Context, topic: Topic) =
        (topic.sets.map { it.id } + QuizSession.MOCK_ID).count { attempts(context, topic.id, it) > 0 }
}
