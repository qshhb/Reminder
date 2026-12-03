package com.qshhb.reminder.ui.easteregg

import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.createGraph
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.qshhb.reminder.ui.navigation.MiuixNavHost
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 使用真实导航宿主验证标题入口，不启动 ReminderApp，也不执行任何更新请求。 */
@RunWith(AndroidJUnit4::class)
class ReminderTitleNavigationTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var navController: NavHostController

    private fun showTitle() {
        composeRule.setContent {
            MaterialTheme {
                navController = rememberNavController()
                val graph = remember(navController) {
                    navController.createGraph(startDestination = "home") {
                        composable("home") { }
                        composable("message") { }
                    }
                }
                MiuixNavHost(navController = navController, graph = graph) { entry ->
                    when (entry.destination.route) {
                        "home" -> ReminderTitle(
                            pageKey = 1,
                            enabled = true,
                            onOpenMessage = { navController.navigate("message") }
                        )
                        "message" -> Text("隐藏页面")
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun coldStartWithoutUpdateCheckResumesHome() {
        showTitle()
        composeRule.runOnIdle {
            assertEquals(Lifecycle.State.RESUMED, navController.currentBackStackEntry!!.lifecycle.currentState)
        }
    }

    @Test
    fun coldStartOpensMessageOnlyOnTenthTapWithoutUpdateCheck() {
        showTitle()
        repeat(9) { composeRule.onNodeWithContentDescription("Reminder").performClick() }
        composeRule.runOnIdle { assertEquals("home", navController.currentDestination!!.route) }
        composeRule.onNodeWithContentDescription("Reminder").performClick()
        composeRule.onNodeWithText("隐藏页面").assertIsDisplayed()
        composeRule.runOnIdle { assertEquals("message", navController.currentDestination!!.route) }
    }
}
