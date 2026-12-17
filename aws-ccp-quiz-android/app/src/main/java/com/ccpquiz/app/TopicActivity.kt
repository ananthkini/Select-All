package com.ccpquiz.app

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView

/** A topic's question papers plus its full mock exam. */
class TopicActivity : Activity() {

    private lateinit var topic: Topic
    private lateinit var list: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        topic = QuestionBank.topic(this, intent.getStringExtra(EXTRA_TOPIC).orEmpty()) ?: run { finish(); return }

        val root = vertical(this)
        val head = header(topic.title, if (topic.exam.isBlank()) "Practice question papers" else "${topic.exam} practice question papers")
        root.addView(head, matchWrap())
        list = vertical(this).apply { setPadding(dp(16), dp(12), dp(16), dp(24)) }
        val scroll = ScrollView(this).apply { addView(list); clipToPadding = false }
        root.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
        fitSystemBars(root, head, scroll)
    }

    override fun onResume() {
        super.onResume()
        if (::topic.isInitialized) render()
    }

    private fun render() {
        list.removeAllViews()
        val weights = topic.domains.joinToString(", ") { "${it.title} ${it.weight}%" }
        list.addView(text(
            "Papers follow the exam's domain weightings: $weights. Pass mark: ${topic.passPercent}%.",
            13f, Palette.MUTED
        ), matchWrap().margins(this, 4, 4, 4, 8))

        topic.sets.forEach { set ->
            list.addView(card(
                set.title,
                "${set.questions.size} questions" + if (set.description.isNotBlank()) " · ${set.description}" else "",
                set.id.toString(),
                Palette.NAVY,
                set.id
            ) {
                QuizSession.active = QuizSession.forSet(topic, set)
                startActivity(Intent(this, QuizActivity::class.java))
            }, matchWrap().margins(this, 0, 8, 0, 4))
        }

        if (topic.mockSize > 0) {
            val size = minOf(topic.mockSize, topic.questionCount)
            list.addView(card(
                "Full Mock Exam",
                "$size random questions from all papers, weighted like the real exam",
                "★",
                topic.accent,
                QuizSession.MOCK_ID
            ) {
                QuizSession.active = QuizSession.mock(topic)
                startActivity(Intent(this, QuizActivity::class.java))
            }, matchWrap().margins(this, 0, 16, 0, 4))
        }

        list.addView(text(
            "Tip: tap an answer to see instantly whether it is right (green) or wrong (red), " +
                "with an explanation for every option.",
            13f, Palette.MUTED
        ), matchWrap().margins(this, 4, 16, 4, 0))
    }

    private fun card(title: String, subtitle: String, badgeText: String, accent: Int, id: Int, onClick: () -> Unit) =
        horizontal(this).apply {
            background = ripple(Palette.CARD, Palette.BORDER, 1, 14)
            setPadding(dp(16), dp(16), dp(16), dp(16))
            isClickable = true
            setOnClickListener { onClick() }

            val badge = text(badgeText, 20f, Color.WHITE, true).apply {
                gravity = Gravity.CENTER
                background = rounded(accent, radiusDp = 24)
            }
            addView(badge, LinearLayout.LayoutParams(dp(48), dp(48)))

            val ctx = this@TopicActivity
            val col = vertical(ctx)
            col.addView(text(title, 18f, Palette.TEXT, true))
            col.addView(text(subtitle, 13f, Palette.MUTED).apply { setPadding(0, dp(2), 0, dp(6)) })
            val best = Scores.best(ctx, topic.id, id)
            val attempts = Scores.attempts(ctx, topic.id, id)
            if (best >= 0) {
                val passed = best >= topic.passPercent
                col.addView(chip(
                    "Best: $best% · $attempts attempt" + (if (attempts == 1) "" else "s"),
                    if (passed) Palette.GREEN_BG else Palette.RED_BG,
                    if (passed) Palette.GREEN else Palette.RED
                ), wrap())
            } else {
                col.addView(chip("Not attempted", Palette.GREY_BG, Palette.MUTED), wrap())
            }
            addView(col, weighted().margins(ctx, 14))
            addView(text("›", 28f, Palette.MUTED))
        }

    companion object {
        const val EXTRA_TOPIC = "topic"
    }
}
