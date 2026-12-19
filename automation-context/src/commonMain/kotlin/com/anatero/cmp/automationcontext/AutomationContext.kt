package com.anatero.cmp.automationcontext

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.modifier.ProvidableModifierLocal
import androidx.compose.ui.modifier.modifierLocalConsumer
import androidx.compose.ui.modifier.modifierLocalOf
import androidx.compose.ui.modifier.modifierLocalProvider
import androidx.compose.ui.platform.testTag

/**
 * The automation context in effect at a node: the names of every [automationContext] above it, joined with `_`.
 * Empty when there is none.
 */
public val ModifierLocalAutomationContext: ProvidableModifierLocal<String> = modifierLocalOf { "" }

/**
 * Adds [context] to the automation context of everything inside this node, after any context set above it.
 *
 * ```
 * Column(Modifier.automationContext("settings_screen")) {
 *     Button(onClick = {}, modifier = Modifier.automationButton("logout")) { }
 * }
 * ```
 * The button's id is `settings_screen_logout_button`.
 */
@Composable
public fun Modifier.automationContext(context: String): Modifier {
    var parent by remember { mutableStateOf<String?>(null) }
    return this then Modifier
        .modifierLocalConsumer { parent = ModifierLocalAutomationContext.current }
        .modifierLocalProvider(ModifierLocalAutomationContext) { automationPath(parent, context) }
}

/**
 * Gives this node the automation id [id], after the automation context it sits in.
 *
 * - **Android:** a test tag exposed as a resource id, `<package>:id/<context>_<id>`, so UiAutomator, Espresso,
 *   Appium and agents find it.
 * - **Desktop and iOS:** a test tag, `<context>_<id>`, which UI tests and tools read from the semantics tree.
 * - **Every platform:** when the app or a tool provides a [LocalAutomationIdListener] (probe's `ProbeRoot` does, in
 *   debug builds only), the id's bounds go to it too. On the web that's the only way tools learn the ids, since test
 *   tags never reach the page. Without one, nothing is reported.
 */
@Composable
public expect fun Modifier.automationId(id: String): Modifier

/**
 * Adds `index_<index>` to the automation context, so each item of a list gets its own ids.
 *
 * ```
 * items.forEachIndexed { index, item ->
 *     Row(Modifier.automationIndex(index)) { Text(item.name, Modifier.automationText("name")) }
 * }
 * ```
 */
@Composable
public fun Modifier.automationIndex(index: Int): Modifier = automationContext("index_$index")

/** Gives a text the automation id `<id>_text`. */
@Composable
public fun Modifier.automationText(id: String): Modifier = this.automationId("${id}_text")

/** Gives a button the automation id `<id>_button`. */
@Composable
public fun Modifier.automationButton(id: String): Modifier = this.automationId("${id}_button")

/** Gives a text field the automation id `<id>_text_field`. */
@Composable
public fun Modifier.automationTextField(id: String): Modifier = this.automationId("${id}_text_field")

internal fun automationPath(parent: String?, name: String): String =
    if (parent.isNullOrEmpty()) name else "${parent}_$name"

/**
 * Told where each automation id is, on platforms whose test tags tools can't read (the web). Bounds are in window
 * pixels, clipped to the window and the element's parents, so an element scrolled or placed out of sight is still
 * reported, with empty bounds. Null comes only when the element leaves the composition, or its id changes, for the
 * id it had.
 *
 * Give one to the UI through [LocalAutomationIdListener], from your DI or by hand. Debugging tools do it for you:
 * probe's `ProbeRoot` provides its own, in debug builds only.
 */
public fun interface AutomationIdListener {
    /** Called with the full [id]'s [bounds] each time it is placed, and with null for an id that no longer exists. */
    public fun onBounds(id: String, bounds: Rect?)
}

/**
 * The [AutomationIdListener] for everything inside it. None by default, so release builds report nothing:
 *
 * ```
 * val registry = koinInject<AutomationIdRegistry>()       // or AutomationIdRegistry(), or your own listener
 * CompositionLocalProvider(LocalAutomationIdListener provides registry) { App() }
 * ```
 */
public val LocalAutomationIdListener: ProvidableCompositionLocal<AutomationIdListener?> = staticCompositionLocalOf { null }

/**
 * A ready [AutomationIdListener] that keeps where each id is now, for a test or a tool to read. Create it yourself or
 * declare it in your DI (`single { AutomationIdRegistry() }`), then provide it with [LocalAutomationIdListener].
 */
public class AutomationIdRegistry : AutomationIdListener {
    /** Each id in the composition, and its bounds in window pixels: empty when it is out of sight. */
    public val bounds: StateFlow<Map<String, Rect>>
        field = MutableStateFlow<Map<String, Rect>>(emptyMap())

    override fun onBounds(id: String, bounds: Rect?) {
        this.bounds.update { if (bounds == null) it - id else it + (id to bounds) }
    }
}

/**
 * Gives this node the test tag [tag] makes of its full id, `<context>_<id>`, and reports its bounds like
 * [reportAutomationBounds].
 */
@Composable
internal fun Modifier.automationTestTag(id: String, tag: (String) -> String = { it }): Modifier {
    var parent by remember { mutableStateOf<String?>(null) }
    return this.reportAutomationBounds(id) then Modifier
        .modifierLocalConsumer { parent = ModifierLocalAutomationContext.current }
        .testTag(tag(automationPath(parent, id)))
}

/** Reports this node's bounds to the [LocalAutomationIdListener] around it, if there is one, under its full id. */
@Composable
internal fun Modifier.reportAutomationBounds(id: String): Modifier {
    val listener = LocalAutomationIdListener.current ?: return this
    var path by remember { mutableStateOf<String?>(null) }
    val placed = remember { PlacedBounds() }
    DisposableEffect(path, listener) {
        val reported = path
        if (reported != null) placed.bounds?.let { listener.onBounds(reported, it) }
        onDispose { if (reported != null) listener.onBounds(reported, null) }
    }
    return this then Modifier
        .modifierLocalConsumer { path = automationPath(ModifierLocalAutomationContext.current, id) }
        .onGloballyPositioned { coordinates ->
            val bounds = coordinates.boundsInWindow()
            placed.bounds = bounds
            path?.let { listener.onBounds(it, bounds) }
        }
}

private class PlacedBounds {
    var bounds: Rect? = null
}
