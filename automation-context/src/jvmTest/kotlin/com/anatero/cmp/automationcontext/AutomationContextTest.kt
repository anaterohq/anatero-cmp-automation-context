package com.anatero.cmp.automationcontext

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.modifier.modifierLocalConsumer
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class AutomationContextTest {

    @Test
    fun nestedContextsJoinFromTheOutside() = runComposeUiTest {
        var seen by mutableStateOf("")
        setContent {
            Box(Modifier.automationContext("settings_screen")) {
                Box(Modifier.automationIndex(2)) {
                    Box(Modifier.modifierLocalConsumer { seen = ModifierLocalAutomationContext.current })
                }
            }
        }
        waitForIdle()
        assertEquals("settings_screen_index_2", seen)
    }

    @Test
    fun onDesktopTheIdIsATestTag() = runComposeUiTest {
        setContent {
            Box(Modifier.automationContext("settings_screen")) {
                Box(Modifier.automationButton("logout"))
            }
        }
        onNodeWithTag("settings_screen_logout_button").assertExists()
    }

    @Test
    fun anIdWithoutContextIsItsOwnTag() = runComposeUiTest {
        setContent { Box(Modifier.automationId("logout")) }
        onNodeWithTag("logout").assertExists()
    }

    @Test
    fun contextsIndexesAndTheIdMakeOnePath() = runComposeUiTest {
        setContent {
            Box(Modifier.automationContext("tasks_screen")) {
                Box(Modifier.automationContext("list")) {
                    for (index in 0..1) {
                        Box(Modifier.automationIndex(index)) {
                            Box(Modifier.automationContext("row")) {
                                Box(Modifier.automationId("title"))
                            }
                        }
                    }
                }
            }
        }
        onNodeWithTag("tasks_screen_list_index_0_row_title").assertExists()
        onNodeWithTag("tasks_screen_list_index_1_row_title").assertExists()
    }

    @Test
    fun eachKindOfElementAddsItsSuffix() = runComposeUiTest {
        setContent {
            Box(Modifier.automationContext("profile_screen")) {
                Box(Modifier.automationText("name"))
                Box(Modifier.automationButton("save"))
                Box(Modifier.automationTextField("email"))
            }
        }
        onNodeWithTag("profile_screen_name_text").assertExists()
        onNodeWithTag("profile_screen_save_button").assertExists()
        onNodeWithTag("profile_screen_email_text_field").assertExists()
    }

    @Test
    fun aSiblingContextDoesNotLeakIntoTheNextOne() = runComposeUiTest {
        setContent {
            Box(Modifier.automationContext("screen")) {
                Box(Modifier.automationContext("header")) { Box(Modifier.automationText("title")) }
                Box(Modifier.automationContext("footer")) { Box(Modifier.automationText("title")) }
            }
        }
        onNodeWithTag("screen_header_title_text").assertExists()
        onNodeWithTag("screen_footer_title_text").assertExists()
        onNodeWithTag("screen_header_footer_title_text").assertDoesNotExist()
    }

    @Test
    fun whenItsContextChangesTheTagFollows() = runComposeUiTest {
        var index by mutableStateOf(0)
        setContent {
            Box(Modifier.automationIndex(index)) { Box(Modifier.automationText("title")) }
        }
        onNodeWithTag("index_0_title_text").assertExists()
        index = 1
        onNodeWithTag("index_1_title_text").assertExists()
        onNodeWithTag("index_0_title_text").assertDoesNotExist()
    }

    @Test
    fun aProvidedRegistryKnowsWhereEachIdIsAndForgetsItWhenItLeaves() = runComposeUiTest {
        val registry = AutomationIdRegistry()
        var shown by mutableStateOf(true)
        setContent {
            CompositionLocalProvider(LocalAutomationIdListener provides registry) {
                Box(Modifier.automationContext("settings_screen")) {
                    if (shown) Box(Modifier.size(40.dp).automationButton("logout"))
                }
            }
        }
        waitForIdle()
        assertEquals(40f, registry.bounds.value.getValue("settings_screen_logout_button").width)
        shown = false
        waitForIdle()
        assertEquals(emptyMap(), registry.bounds.value)
    }

    @Test
    fun theListenerHearsTheBoundsAgainWhenTheElementMoves() = runComposeUiTest {
        val registry = AutomationIdRegistry()
        var left by mutableStateOf(0.dp)
        setContent {
            CompositionLocalProvider(LocalAutomationIdListener provides registry) {
                Box(Modifier.size(300.dp)) {
                    Box(Modifier.offset(x = left, y = 10.dp).size(40.dp).automationButton("logout"))
                }
            }
        }
        waitForIdle()
        assertEquals(Rect(0f, 10f, 40f, 50f), registry.bounds.value.getValue("logout_button"))
        left = 100.dp
        waitForIdle()
        assertEquals(Rect(100f, 10f, 140f, 50f), registry.bounds.value.getValue("logout_button"))
    }

    @Test
    fun theListenerHearsNullWhenTheElementLeavesTheComposition() = runComposeUiTest {
        val heard = mutableListOf<Pair<String, Rect?>>()
        val listener = AutomationIdListener { id, bounds -> heard += id to bounds }
        var shown by mutableStateOf(true)
        setContent {
            CompositionLocalProvider(LocalAutomationIdListener provides listener) {
                if (shown) Box(Modifier.size(40.dp).automationText("name"))
            }
        }
        waitForIdle()
        assertEquals("name_text" to Rect(0f, 0f, 40f, 40f), heard.last())
        shown = false
        waitForIdle()
        assertEquals("name_text" to null, heard.last())
    }

    @Test
    fun anElementOutsideTheWindowKeepsEmptyBoundsRatherThanNull() = runComposeUiTest {
        val registry = AutomationIdRegistry()
        setContent {
            CompositionLocalProvider(LocalAutomationIdListener provides registry) {
                Box(Modifier.requiredWidth(20_000.dp)) {
                    Box(Modifier.align(Alignment.TopEnd).size(40.dp).automationButton("logout"))
                }
            }
        }
        waitForIdle()
        onNodeWithTag("logout_button").assertExists().assertIsNotDisplayed()
        val bounds = registry.bounds.value["logout_button"]
        assertNotNull(bounds)
        assertTrue(bounds.isEmpty)
    }

    @Test
    fun whenItsIdChangesTheBoundsMoveToTheNewId() = runComposeUiTest {
        val registry = AutomationIdRegistry()
        var id by mutableStateOf("save")
        setContent {
            CompositionLocalProvider(LocalAutomationIdListener provides registry) {
                Box(Modifier.size(40.dp).automationButton(id))
            }
        }
        waitForIdle()
        assertEquals(setOf("save_button"), registry.bounds.value.keys)
        id = "send"
        waitForIdle()
        assertEquals(mapOf("send_button" to Rect(0f, 0f, 40f, 40f)), registry.bounds.value)
        onNodeWithTag("send_button").assertExists()
    }

    @Test
    fun aNewListenerHearsWhereTheIdsAlreadyAre() = runComposeUiTest {
        val first = AutomationIdRegistry()
        val second = AutomationIdRegistry()
        var listener by mutableStateOf(first)
        setContent {
            CompositionLocalProvider(LocalAutomationIdListener provides listener) {
                Box(Modifier.size(40.dp).automationButton("logout"))
            }
        }
        waitForIdle()
        assertEquals(setOf("logout_button"), first.bounds.value.keys)
        listener = second
        waitForIdle()
        assertEquals(emptyMap(), first.bounds.value)
        assertEquals(mapOf("logout_button" to Rect(0f, 0f, 40f, 40f)), second.bounds.value)
    }

    @Test
    fun whenItsContextChangesTheBoundsMoveToTheNewPath() = runComposeUiTest {
        val registry = AutomationIdRegistry()
        var index by mutableStateOf(0)
        setContent {
            CompositionLocalProvider(LocalAutomationIdListener provides registry) {
                Box(Modifier.automationIndex(index)) {
                    Box(Modifier.size(40.dp).automationText("title"))
                }
            }
        }
        waitForIdle()
        assertEquals(setOf("index_0_title_text"), registry.bounds.value.keys)
        index = 1
        waitForIdle()
        assertEquals(mapOf("index_1_title_text" to Rect(0f, 0f, 40f, 40f)), registry.bounds.value)
    }

    @Test
    fun oneIdLeavingKeepsTheOthers() = runComposeUiTest {
        val registry = AutomationIdRegistry()
        var second by mutableStateOf(true)
        setContent {
            CompositionLocalProvider(LocalAutomationIdListener provides registry) {
                Box(Modifier.size(40.dp).automationButton("save"))
                if (second) Box(Modifier.size(40.dp).automationButton("cancel"))
            }
        }
        waitForIdle()
        assertEquals(setOf("save_button", "cancel_button"), registry.bounds.value.keys)
        second = false
        waitForIdle()
        assertEquals(setOf("save_button"), registry.bounds.value.keys)
    }

    @Test
    fun withoutAListenerNothingIsReported() = runComposeUiTest {
        val registry = AutomationIdRegistry()
        setContent { Box(Modifier.size(40.dp).automationButton("logout")) }
        waitForIdle()
        assertEquals(emptyMap(), registry.bounds.value)
    }
}
