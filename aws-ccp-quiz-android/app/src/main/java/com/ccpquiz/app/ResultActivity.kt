package com.ccpquiz.app

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView

class ResultActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val session = QuizSession.active ?: run { finish(); return }
        val total = session.questions.size
        val correct = session.correctCount
        val pct = correct * 100 / total
        val topic = session.topic
        val passed = pct >= topic.passPercent
        // Real exams report a scaled score; this linear conversion is only an approximation.
        val scaled = topic.scaledScore

        val root = vertical(this)
        val head = header("Results", session.title)
        root.addView(head, matchWrap())
        val body = vertical(this).apply { setPadding(dp(16), dp(16), dp(16), dp(24)) }
        root.addView(ScrollView(this).apply { addView(body) },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        // Score card
        val scoreCard = object : LinearLayout(this) {
            override fun addView(child: android.view.View?) {
                (child as? android.widget.TextView)?.gravity = Gravity.CENTER
                super.addView(child)
            }
        }.apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = rounded(if (passed) Palette.GREEN_BG else Palette.RED_BG,
                if (passed) Palette.GREEN else Palette.RED, 2, 16)
            setPadding(dp(16), dp(20), dp(16), dp(20))
        }
        scoreCard.addView(text("$pct%", 48f, if (passed) Palette.GREEN else Palette.RED, true))
        scoreCard.addView(text(if (passed) "PASS" else "FAIL — keep practising!", 18f,
            if (passed) Palette.GREEN else Palette.RED, true))
        val detail = "$correct of $total correct" +
            (scaled?.let { " · approx. scaled score ${it.of(correct, total)} / ${it.max}" } ?: "")
        scoreCard.addView(text(detail,
            14f, Palette.MUTED).apply { gravity = Gravity.CENTER; setPadding(0, dp(6), 0, 0) })
        val passLine = scaled?.let { "Passing score: ${it.pass} / ${it.max} (practice pass mark ${topic.passPercent}%)" }
            ?: "Pass mark: ${topic.passPercent}%"
        scoreCard.addView(text(passLine, 13f, Palette.MUTED))
        body.addView(scoreCard, matchWrap())

        // Domain breakdown
        body.addView(text("Score by domain", 17f, Palette.TEXT, true), matchWrap().margins(this, t = 20, b = 4))
        topic.domains.forEach { d ->
            val idx = session.questions.indices.filter { session.questions[it].domain === d }
            if (idx.isEmpty()) return@forEach
            val c = idx.count { session.isCorrect(it) }
            val p = c * 100 / idx.size
            val box = vertical(this).apply {
                background = rounded(Palette.CARD, Palette.BORDER, 1, 12)
                setPadding(dp(14), dp(10), dp(14), dp(12))
            }
            val r = horizontal(this)
            r.addView(text(d.title, 15f, Palette.TEXT, true), weighted())
            r.addView(text("$c / ${idx.size}", 15f, Palette.MUTED, true), wrap())
            box.addView(r, matchWrap())
            box.addView(ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 100; progress = p
                progressTintList = android.content.res.ColorStateList.valueOf(
                    if (p >= topic.passPercent) Palette.GREEN else Palette.RED)
            }, matchWrap().margins(this, t = 6))
            body.addView(box, matchWrap().margins(this, t = 8))
        }

        // Wrong answers list
        val wrong = session.questions.indices.filter { !session.isCorrect(it) }
        if (wrong.isNotEmpty()) {
            body.addView(text("Questions to revisit (${wrong.size})", 17f, Palette.TEXT, true),
                matchWrap().margins(this, t = 20, b = 4))
            wrong.forEach { i ->
                val q = session.questions[i]
                val item = vertical(this).apply {
                    background = ripple(Palette.CARD, Palette.BORDER, 1, 12)
                    setPadding(dp(14), dp(10), dp(14), dp(10))
                    isClickable = true
                    setOnClickListener { openReview(i) }
                }
                item.addView(text("Q${i + 1} · ${q.domain.title}", 12f, Palette.RED, true))
                item.addView(text(q.text, 14f, Palette.TEXT).apply { maxLines = 3 })
                body.addView(item, matchWrap().margins(this, t = 8))
            }
        }

        // Actions
        val nav = horizontal(this).apply {
            setBackgroundColor(Color.WHITE)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            elevation = dp(8).toFloat()
        }
        nav.addView(button("Review all", Palette.GREY_BG, Palette.NAVY) { openReview(0) },
            weighted().margins(this, r = 4))
        nav.addView(button("Retake", Palette.GREY_BG, Palette.NAVY) { retake(session) },
            weighted().margins(this, l = 4, r = 4))
        nav.addView(button("Home", Palette.ORANGE, Palette.NAVY) { finish() },
            weighted().margins(this, l = 4))
        root.addView(nav, matchWrap())
        setContentView(root)
        fitSystemBars(root, head, nav)
    }

    private fun openReview(start: Int) {
        startActivity(Intent(this, QuizActivity::class.java)
            .putExtra(QuizActivity.EXTRA_REVIEW, true)
            .putExtra(QuizActivity.EXTRA_START, start))
    }

    private fun retake(old: QuizSession) {
        QuizSession.active = QuizSession.retake(old)
        startActivity(Intent(this, QuizActivity::class.java))
        finish()
    }
}
