package com.ccpquiz.app

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView

class QuizActivity : Activity() {

    private lateinit var session: QuizSession
    private var review = false

    private lateinit var headerTitle: TextView
    private lateinit var headerCounter: TextView
    private lateinit var headerScore: TextView
    private lateinit var progress: ProgressBar
    private lateinit var scroll: ScrollView
    private lateinit var body: LinearLayout
    private lateinit var prevBtn: TextView
    private lateinit var nextBtn: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val s = QuizSession.active
        if (s == null) { finish(); return }
        session = s
        review = intent.getBooleanExtra(EXTRA_REVIEW, false)
        if (review) session.current = intent.getIntExtra(EXTRA_START, 0)

        val root = vertical(this)

        // Header
        val head = vertical(this).apply {
            setBackgroundColor(Palette.NAVY)
            setPadding(dp(20), dp(14), dp(20), dp(12))
        }
        headerTitle = text(session.title + if (review) " · Review" else "", 18f, Color.WHITE, true)
        head.addView(headerTitle)
        val row = horizontal(this)
        headerCounter = text("", 13f, Color.parseColor("#C9D1D9"))
        headerScore = text("", 13f, Color.parseColor("#C9D1D9")).apply { gravity = Gravity.END }
        row.addView(headerCounter, weighted())
        row.addView(headerScore, wrap())
        head.addView(row, matchWrap().margins(this, t = 4))
        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = session.questions.size
            progressTintList = android.content.res.ColorStateList.valueOf(Palette.ORANGE)
        }
        head.addView(progress, matchWrap().margins(this, t = 6))
        root.addView(head, matchWrap())

        // Question body
        body = vertical(this).apply { setPadding(dp(16), dp(16), dp(16), dp(24)) }
        scroll = ScrollView(this).apply { addView(body) }
        root.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        // Bottom navigation
        val nav = horizontal(this).apply {
            setBackgroundColor(Color.WHITE)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            elevation = dp(8).toFloat()
        }
        prevBtn = button("‹ Previous", Palette.GREY_BG, Palette.NAVY) { go(session.current - 1) }
        nextBtn = button("Next ›", Palette.ORANGE, Palette.NAVY) { onNext() }
        nav.addView(prevBtn, weighted().margins(this, r = 6))
        nav.addView(nextBtn, weighted().margins(this, l = 6))
        root.addView(nav, matchWrap())

        setContentView(root)
        fitSystemBars(root, head, nav)
        render()
    }

    private fun go(index: Int) {
        if (index !in session.questions.indices) return
        session.current = index
        render()
        scroll.scrollTo(0, 0)
    }

    private fun onNext() {
        val last = session.current == session.questions.lastIndex
        if (!last) { go(session.current + 1); return }
        if (review) { finish(); return }
        val unanswered = session.questions.size - session.answeredCount
        if (unanswered > 0) {
            AlertDialog.Builder(this)
                .setTitle("Finish quiz?")
                .setMessage("You have $unanswered unanswered question(s). They will be marked incorrect.")
                .setPositiveButton("Finish") { _, _ -> finishQuiz() }
                .setNegativeButton("Keep going", null)
                .show()
        } else finishQuiz()
    }

    private fun finishQuiz() {
        val pct = session.correctCount * 100 / session.questions.size
        Scores.record(this, session.topic.id, session.setId, pct)
        startActivity(Intent(this, ResultActivity::class.java))
        finish()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (review || session.answeredCount == 0) { super.onBackPressed(); return }
        AlertDialog.Builder(this)
            .setTitle("Leave quiz?")
            .setMessage("Your progress in this attempt will be lost.")
            .setPositiveButton("Leave") { _, _ -> finish() }
            .setNegativeButton("Stay", null)
            .show()
    }

    private fun render() {
        val i = session.current
        val q = session.questions[i]
        val answered = session.isAnswered(i)
        val reveal = answered || review

        headerCounter.text = "Question ${i + 1} of ${session.questions.size}"
        val correct = session.correctCount
        val wrong = session.answeredCount - correct
        headerScore.text = "✓ $correct   ✗ $wrong"
        progress.progress = i + 1

        prevBtn.visibility = if (i == 0) View.INVISIBLE else View.VISIBLE
        nextBtn.text = when {
            i < session.questions.lastIndex -> "Next ›"
            review -> "Done"
            else -> "Finish ✓"
        }

        body.removeAllViews()
        body.addView(chip(q.domain.title, Color.parseColor("#E8EEF7"), Palette.NAVY), wrap())
        body.addView(text(q.text, 18f, Palette.TEXT, true), matchWrap().margins(this, t = 12))
        if (q.isMulti) {
            val word = listOf("", "ONE", "TWO", "THREE", "FOUR").getOrElse(q.answerCount) { q.answerCount.toString() }
            val picked = session.selections[i].size
            val hint = if (reveal) "Select $word." else "Select $word. ($picked of ${q.answerCount} selected)"
            body.addView(text(hint, 14f, Palette.ORANGE, true), matchWrap().margins(this, t = 6))
        }

        q.options.forEachIndexed { idx, opt ->
            body.addView(optionView(i, idx, opt, reveal), matchWrap().margins(this, t = 12))
        }

        if (reveal) {
            val ok = session.isCorrect(i)
            val verdict = when {
                !answered -> "Not answered"
                ok -> "Correct! Well done."
                else -> "Incorrect. The correct answer is highlighted in green."
            }
            body.addView(text(verdict, 15f, if (ok) Palette.GREEN else Palette.RED, true).apply {
                background = rounded(if (ok) Palette.GREEN_BG else Palette.RED_BG, radiusDp = 10)
                setPadding(dp(14), dp(10), dp(14), dp(10))
            }, matchWrap().margins(this, t = 16))
        }
    }

    private fun optionView(qi: Int, idx: Int, opt: Option, reveal: Boolean): View {
        val selected = idx in session.selections[qi]
        // What state should this option show?
        val showGreen = (reveal && opt.correct) || (selected && opt.correct)
        val showRed = selected && !opt.correct
        val showExplanation = reveal || selected

        val (fill, stroke) = when {
            showRed -> Palette.RED_BG to Palette.RED
            showGreen -> Palette.GREEN_BG to Palette.GREEN
            reveal -> Palette.GREY_BG to Palette.BORDER
            else -> Palette.CARD to Palette.BORDER
        }

        val card = vertical(this).apply {
            background = if (reveal) rounded(fill, stroke, if (selected || showGreen) 2 else 1)
            else ripple(fill, stroke, if (selected) 2 else 1)
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }

        val row = horizontal(this)
        val letterColor = when { showRed -> Palette.RED; showGreen -> Palette.GREEN; else -> Palette.NAVY }
        val letter = text(('A' + idx).toString(), 14f, Color.WHITE, true).apply {
            gravity = Gravity.CENTER
            background = rounded(letterColor, radiusDp = 14)
        }
        row.addView(letter, LinearLayout.LayoutParams(dp(28), dp(28)))
        row.addView(text(opt.text, 16f, Palette.TEXT), weighted().margins(this, l = 12))
        val mark = when { showRed -> "✗"; showGreen -> "✓"; else -> "" }
        if (mark.isNotEmpty()) row.addView(text(mark, 20f, letterColor, true), wrap().margins(this, l = 8))
        card.addView(row, matchWrap())

        if (showExplanation) {
            val label = if (opt.correct) "Correct: " else "Incorrect: "
            val color = when {
                opt.correct -> Palette.GREEN
                selected -> Palette.RED
                else -> Palette.MUTED
            }
            val span = android.text.SpannableStringBuilder(label + opt.explanation).apply {
                setSpan(android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, label.length, 0)
                setSpan(android.text.style.ForegroundColorSpan(color), 0, label.length, 0)
            }
            card.addView(text(span, 14f, Palette.MUTED), matchWrap().margins(this, l = 40, t = 8))
        }

        if (!reveal && !selected) {
            card.isClickable = true
            card.setOnClickListener { select(qi, idx) }
        }
        return card
    }

    private fun select(qi: Int, idx: Int) {
        val sel = session.selections[qi]
        if (session.isAnswered(qi) || idx in sel) return
        sel += idx
        render()
    }

    companion object {
        const val EXTRA_REVIEW = "review"
        const val EXTRA_START = "start"
    }
}
