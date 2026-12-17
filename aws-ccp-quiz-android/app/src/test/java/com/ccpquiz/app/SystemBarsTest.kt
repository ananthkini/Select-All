package com.ccpquiz.app

import android.graphics.Insets
import android.view.ViewGroup
import android.view.WindowInsets
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Android 15+ draws apps edge-to-edge: the bottom buttons must stay above the navigation bar. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class SystemBarsTest {

    private val statusBar = 72
    private val navBar = 126

    private fun barsInsets() = WindowInsets.Builder()
        .setInsets(WindowInsets.Type.statusBars(), Insets.of(0, statusBar, 0, 0))
        .setInsets(WindowInsets.Type.navigationBars(), Insets.of(0, 0, 0, navBar))
        .build()

    private fun check(activity: android.app.Activity) {
        val root = (activity.findViewById<ViewGroup>(android.R.id.content)).getChildAt(0) as ViewGroup
        val top = root.getChildAt(0)
        val bottom = root.getChildAt(root.childCount - 1)
        val topBefore = top.paddingTop
        val bottomBefore = bottom.paddingBottom
        root.dispatchApplyWindowInsets(barsInsets())
        assertEquals(topBefore + statusBar, top.paddingTop)
        assertEquals(bottomBefore + navBar, bottom.paddingBottom)
        // Applying insets again (e.g. after rotation) must not stack the padding.
        root.dispatchApplyWindowInsets(barsInsets())
        assertEquals(bottomBefore + navBar, bottom.paddingBottom)
    }

    @Test
    fun quizNextButtonClearsNavigationBar() {
        QuizSession.active = QuestionBank.topics(RuntimeEnvironment.getApplication())[0].let { QuizSession.forSet(it, it.sets[0]) }
        check(Robolectric.buildActivity(QuizActivity::class.java).setup().get())
    }

    @Test
    fun resultButtonsClearNavigationBar() {
        QuizSession.active = QuestionBank.topics(RuntimeEnvironment.getApplication())[0].let { QuizSession.forSet(it, it.sets[0]) }
        check(Robolectric.buildActivity(ResultActivity::class.java).setup().get())
    }

    @Test
    fun homeListClearsNavigationBar() {
        check(Robolectric.buildActivity(MainActivity::class.java).setup().get())
    }
}
