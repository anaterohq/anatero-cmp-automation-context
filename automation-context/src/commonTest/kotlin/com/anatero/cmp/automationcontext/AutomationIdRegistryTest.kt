package com.anatero.cmp.automationcontext

import androidx.compose.ui.geometry.Rect
import kotlin.test.Test
import kotlin.test.assertEquals

class AutomationIdRegistryTest {

    @Test
    fun startsEmpty() {
        assertEquals(emptyMap(), AutomationIdRegistry().bounds.value)
    }

    @Test
    fun keepsTheLatestBoundsOfEachId() {
        val registry = AutomationIdRegistry()
        registry.onBounds("save_button", Rect(0f, 0f, 10f, 10f))
        registry.onBounds("cancel_button", Rect(20f, 0f, 30f, 10f))
        registry.onBounds("save_button", Rect(5f, 5f, 15f, 15f))
        assertEquals(
            mapOf("save_button" to Rect(5f, 5f, 15f, 15f), "cancel_button" to Rect(20f, 0f, 30f, 10f)),
            registry.bounds.value,
        )
    }

    @Test
    fun nullBoundsForgetTheIdOnly() {
        val registry = AutomationIdRegistry()
        registry.onBounds("save_button", Rect(0f, 0f, 10f, 10f))
        registry.onBounds("cancel_button", Rect(20f, 0f, 30f, 10f))
        registry.onBounds("save_button", null)
        assertEquals(mapOf("cancel_button" to Rect(20f, 0f, 30f, 10f)), registry.bounds.value)
    }

    @Test
    fun forgettingAnUnknownIdChangesNothing() {
        val registry = AutomationIdRegistry()
        registry.onBounds("save_button", Rect(0f, 0f, 10f, 10f))
        registry.onBounds("cancel_button", null)
        assertEquals(setOf("save_button"), registry.bounds.value.keys)
    }
}
