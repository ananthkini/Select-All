package com.ccpquiz.app

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.ScrollView

class MainActivity : Activity() {

    private lateinit var list: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = vertical(this)
        val head = header("AWS Cloud Practitioner", "CLF-C02 practice question papers")
        root.addView(head, matchWrap())
        list = vertical(this).apply { setPadding(dp(16), dp(12), dp(16), dp(24)) }
        val scroll = ScrollView(this).apply { addView(list); clipToPadding = false }
        root.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
        fitSystemBars(root, head, scroll)
    }

    override fun onResume() {
        super.onResume()
        render() // refresh best scores after finishing a quiz
    }

    private fun render() {
        list.removeAllViews()
        val sets = QuestionBank.sets(this)

        list.addView(text(
            "Each paper follows the exam's domain weightings: Cloud Concepts 24%, " +
                "Security & Compliance 30%, Cloud Technology & Services 34%, " +
                "Billing, Pricing & Support 12%. Pass mark: ${QuizSession.PASS_PERCENT}%.",
            13f, Palette.MUTED
        ), matchWrap().margins(this, 4, 4, 4, 8))

        sets.forEach { set ->
            list.addView(card(
                set.title,
                "${set.questions.size} questions" + if (set.description.isNotBlank()) " · ${set.description}" else "",
                set.id,
                Palette.NAVY
            ) {
                QuizSession.active = QuizSession.forSet(set)
                startActivity(Intent(this, QuizActivity::class.java))
            }, matchWrap().margins(this, 0, 8, 0, 4))
        }

        list.addView(card(
            "Full Mock Exam",
            "${QuizSession.MOCK_SIZE} random questions from all papers, weighted like the real exam",
            QuizSession.MOCK_ID,
            Palette.ORANGE
        ) {
            QuizSession.active = QuizSession.mock(sets)
            startActivity(Intent(this, QuizActivity::class.java))
        }, matchWrap().margins(this, 0, 16, 0, 4))

        list.addView(text(
            "Tip: tap an answer to see instantly whether it is right (green) or wrong (red), " +
                "with an explanation for every option.",
            13f, Palette.MUTED
        ), matchWrap().margins(this, 4, 16, 4, 0))
    }

    private fun card(title: String, subtitle: String, id: Int, accent: Int, onClick: () -> Unit) =
        horizontal(this).apply {
            background = ripple(Palette.CARD, Palette.BORDER, 1, 14)
            setPadding(dp(16), dp(16), dp(16), dp(16))
            isClickable = true
            setOnClickListener { onClick() }

            val badge = text(if (id == 0) "★" else id.toString(), 20f, Color.WHITE, true).apply {
                gravity = android.view.Gravity.CENTER
                background = rounded(accent, radiusDp = 24)
            }
            addView(badge, LinearLayout.LayoutParams(dp(48), dp(48)))

            val col = vertical(this@MainActivity)
            col.addView(text(title, 18f, Palette.TEXT, true))
            col.addView(text(subtitle, 13f, Palette.MUTED).apply { setPadding(0, dp(2), 0, dp(6)) })
            val best = Scores.best(this@MainActivity, id)
            val attempts = Scores.attempts(this@MainActivity, id)
            if (best >= 0) {
                val passed = best >= QuizSession.PASS_PERCENT
                col.addView(chip(
                    "Best: $best% · $attempts attempt" + (if (attempts == 1) "" else "s"),
                    if (passed) Palette.GREEN_BG else Palette.RED_BG,
                    if (passed) Palette.GREEN else Palette.RED
                ), wrap())
            } else {
                col.addView(chip("Not attempted", Palette.GREY_BG, Palette.MUTED), wrap())
            }
            addView(col, weighted().margins(this@MainActivity, 14))
            addView(text("›", 28f, Palette.MUTED))
        }
}
