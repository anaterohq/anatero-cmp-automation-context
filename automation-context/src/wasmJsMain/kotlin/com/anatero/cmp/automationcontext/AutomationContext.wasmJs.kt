package com.anatero.cmp.automationcontext

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Test tags don't reach the page on the web: Compose draws on a canvas, and its accessibility tree carries roles and
 * labels only. So the id only reports its bounds to the [LocalAutomationIdListener] around it, which the app or a
 * debugging tool provides (probe's `ProbeRoot` does, in debug builds only). Without one, this adds nothing.
 */
@Composable
public actual fun Modifier.automationId(id: String): Modifier = reportAutomationBounds(id)
