package com.ccpquiz.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class QuizFlowTest {

    private fun allTexts(v: View, out: MutableList<TextView> = mutableListOf()): List<TextView> {
        if (v is TextView) out += v
        if (v is ViewGroup) for (i in 0 until v.childCount) allTexts(v.getChildAt(i), out)
        return out
    }

    private fun shot(v: View, name: String) {
        val dir = System.getProperty("screenshotDir").takeUnless { it.isNullOrEmpty() } ?: return
        val root = v.rootView
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        root.measure(
            View.MeasureSpec.makeMeasureSpec(root.width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(root.height, View.MeasureSpec.EXACTLY))
        root.layout(0, 0, root.width, root.height)
        val bmp = Bitmap.createBitmap(root.width.coerceAtLeast(1), root.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bmp))
        File(dir).mkdirs()
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private val app get() = RuntimeEnvironment.getApplication()
    private val aws get() = QuestionBank.topic(app, "aws-ccp")!!

    @Test
    fun everyTopicLoadsWithPapersAndAWorkingMock() {
        val topics = QuestionBank.topics(app)
        assertTrue("expected several topics", topics.size >= 2)
        topics.forEach { t ->
            assertTrue("${t.id} has papers", t.sets.isNotEmpty())
            t.sets.forEach { assertTrue("${t.id} set ${it.id}", it.questions.size >= 50) }
            assertEquals(100, t.domains.sumOf { it.weight })
            t.sets.flatMap { it.questions }.forEach { q -> assertTrue(q.domain in t.domains) }
            val mock = QuizSession.mock(t)
            assertEquals(minOf(t.mockSize, t.questionCount), mock.questions.size)
            assertEquals(mock.questions.size, mock.questions.toSet().size)
        }
    }

    @Test
    fun legacyAwsScoresAreMigrated() {
        app.getSharedPreferences("scores", android.content.Context.MODE_PRIVATE).edit()
            .putInt("best_2", 81).putInt("attempts_2", 3).commit()
        assertEquals(81, Scores.best(app, "aws-ccp", 2))
        assertEquals(3, Scores.attempts(app, "aws-ccp", 2))
        Scores.record(app, "aws-ccp", 2, 90)
        assertEquals(90, Scores.best(app, "aws-ccp", 2))
    }

    @Test
    fun answeringHighlightsAndExplains() {
        val home = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        shot(home.window.decorView, "01_home")
        val topicScreen = Robolectric.buildActivity(
            TopicActivity::class.java,
            android.content.Intent(app, TopicActivity::class.java).putExtra(TopicActivity.EXTRA_TOPIC, "aws-ccp")
        ).setup().get()
        shot(topicScreen.window.decorView, "01b_topic")

        val session = QuizSession.forSet(aws, aws.sets[0])
        QuizSession.active = session
        val quiz = Robolectric.buildActivity(QuizActivity::class.java).setup().get()
        val decor = quiz.window.decorView
        shot(decor, "02_question")

        // Tap a WRONG option on Q1 -> it goes red, correct goes green, explanations appear.
        val q = session.questions[0]
        val wrongIdx = q.options.indexOfFirst { !it.correct }
        val wrongText = allTexts(decor).first { it.text.toString() == q.options[wrongIdx].text }
        (wrongText.parent.parent as View).performClick()
        assertTrue(session.isAnswered(0))
        assertTrue(!session.isCorrect(0))
        val texts = allTexts(decor).map { it.text.toString() }
        q.options.forEach { o -> assertTrue(texts.any { it.endsWith(o.explanation) }) }
        assertTrue(texts.contains("✗") && texts.contains("✓"))
        shot(decor, "03_wrong_answer")

        // Q2: tap the correct option.
        allTexts(decor).first { it.text.toString() == "Next ›" }.performClick()
        val q2 = session.questions[1]
        val rightIdx = q2.options.indexOfFirst { it.correct }
        (allTexts(decor).first { it.text.toString() == q2.options[rightIdx].text }.parent.parent as View).performClick()
        assertTrue(session.isCorrect(1))
        shot(decor, "04_right_answer")

        // Jump to a multi-answer question and pick one correct option (partial state).
        val mi = session.questions.indexOfFirst { it.isMulti }
        session.current = mi - 1
        allTexts(decor).first { it.text.toString() == "Next ›" }.performClick()
        val mq = session.questions[mi]
        val firstCorrect = mq.options.indexOfFirst { it.correct }
        (allTexts(decor).first { it.text.toString() == mq.options[firstCorrect].text }.parent.parent as View).performClick()
        assertTrue(!session.isAnswered(mi))
        shot(decor, "05_multi_partial")
        val secondWrong = mq.options.indexOfFirst { !it.correct }
        (allTexts(decor).first { it.text.toString() == mq.options[secondWrong].text }.parent.parent as View).performClick()
        assertTrue(session.isAnswered(mi) && !session.isCorrect(mi))
        shot(decor, "06_multi_done")

        // Results screen.
        session.questions.indices.forEach { i ->
            if (!session.isAnswered(i)) {
                val qq = session.questions[i]
                qq.options.indices.filter { qq.options[it].correct }.forEach { session.selections[i] += it }
            }
        }
        val result = Robolectric.buildActivity(ResultActivity::class.java).setup().get()
        shot(result.window.decorView, "07_results")
    }
}
