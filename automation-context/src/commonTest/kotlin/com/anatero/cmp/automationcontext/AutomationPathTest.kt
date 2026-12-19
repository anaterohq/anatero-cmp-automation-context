package com.anatero.cmp.automationcontext

import kotlin.test.Test
import kotlin.test.assertEquals

class AutomationPathTest {

    @Test
    fun aNameWithoutContextStandsAlone() {
        assertEquals("logout_button", automationPath(null, "logout_button"))
        assertEquals("logout_button", automationPath("", "logout_button"))
    }

    @Test
    fun aNameFollowsItsContext() {
        assertEquals("settings_screen_logout_button", automationPath("settings_screen", "logout_button"))
    }
}
