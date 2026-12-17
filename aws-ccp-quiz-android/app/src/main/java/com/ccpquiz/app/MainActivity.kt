package com.ccpquiz.app

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView

/** Home screen: the list of certification topics. */
class MainActivity : Activity() {

    private lateinit var list: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = vertical(this)
        val head = header("Certification Practice", "Choose a topic to practise")
        root.addView(head, matchWrap())
        list = vertical(this).apply { setPadding(dp(16), dp(12), dp(16), dp(24)) }
        val scroll = ScrollView(this).apply { addView(list); clipToPadding = false }
        root.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
        fitSystemBars(root, head, scroll)
    }

    override fun onResume() {
        super.onResume()
        render() // refresh progress after finishing a quiz
    }

    private fun render() {
        list.removeAllViews()
        val topics = QuestionBank.topics(this)
        topics.forEach { topic ->
            list.addView(topicCard(topic) {
                startActivity(Intent(this, TopicActivity::class.java).putExtra(TopicActivity.EXTRA_TOPIC, topic.id))
            }, matchWrap().margins(this, 0, 8, 0, 4))
        }
        list.addView(text(
            "${topics.size} topics · ${topics.sumOf { it.questionCount }} questions. " +
                "Original practice questions written to each exam's published blueprint; " +
                "not official exam content.",
            13f, Palette.MUTED
        ), matchWrap().margins(this, 4, 16, 4, 0))
    }

    private fun topicCard(topic: Topic, onClick: () -> Unit) = horizontal(this).apply {
        background = ripple(Palette.CARD, Palette.BORDER, 1, 14)
        setPadding(dp(16), dp(16), dp(16), dp(16))
        isClickable = true
        setOnClickListener { onClick() }

        val badge = text(topic.short, if (topic.short.length > 3) 13f else 16f, Color.WHITE, true).apply {
            gravity = Gravity.CENTER
            background = rounded(topic.accent, radiusDp = 26)
        }
        addView(badge, LinearLayout.LayoutParams(dp(52), dp(52)))

        val ctx = this@MainActivity
        val col = vertical(ctx)
        col.addView(text(topic.title, 17f, Palette.TEXT, true))
        if (topic.exam.isNotBlank()) col.addView(text("Exam ${topic.exam}", 13f, topic.accent.darker(), true))
        col.addView(text(topic.description, 13f, Palette.MUTED).apply { setPadding(0, dp(2), 0, dp(6)) })
        val done = Scores.attemptedPapers(ctx, topic)
        val label = "${topic.sets.size} papers · ${topic.questionCount} questions" +
            if (done > 0) " · $done attempted" else ""
        col.addView(chip(label, Palette.GREY_BG, Palette.MUTED), wrap())
        addView(col, weighted().margins(ctx, 14))
        addView(text("›", 28f, Palette.MUTED))
    }
}
