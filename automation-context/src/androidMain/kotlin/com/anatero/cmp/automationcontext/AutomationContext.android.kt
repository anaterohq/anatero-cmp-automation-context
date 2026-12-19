package com.anatero.cmp.automationcontext

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId

/** A test tag exposed as a resource id, `<package>:id/<context>_<id>`, so UiAutomator, Espresso and Appium find it. */
@Composable
public actual fun Modifier.automationId(id: String): Modifier {
    val packageName = LocalContext.current.packageName
    return automationTestTag(id) { "$packageName:id/$it" }.semantics { testTagsAsResourceId = true }
}
