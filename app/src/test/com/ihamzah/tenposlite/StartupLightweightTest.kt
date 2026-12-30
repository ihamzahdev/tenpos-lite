package com.ihamzah.tenposlite

import android.content.Context
import android.graphics.drawable.VectorDrawable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Gerbang awal harus tampil di Android 10 (target HP lama RAM 2 GB)
 * tanpa memuat dashboard/laporan dan tanpa bitmap logo besar.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StartupAndroid10Test {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun freshInstall_showsOnboardingOnAndroid10() {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(
                androidx.compose.ui.test.hasTestTag("onboarding_screen")
            ).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("onboarding_screen").assertIsDisplayed()
    }

    @Test
    fun logo_isLightweightVector() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val drawable = context.getDrawable(R.drawable.img_tenta_logo)
        assertTrue(
            "Logo harus vector ringan, bukan bitmap besar",
            drawable is VectorDrawable
        )
        assertTrue(drawable!!.intrinsicWidth in 1..256)
        assertTrue(drawable.intrinsicHeight in 1..256)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StartupAndroid14Test {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun freshInstall_showsOnboardingOnAndroid14() {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(
                androidx.compose.ui.test.hasTestTag("onboarding_screen")
            ).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("onboarding_screen").assertIsDisplayed()
    }
}
