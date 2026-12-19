package com.anatero.cmp.automationcontext

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** A test tag, `<context>_<id>`, which UI tests and probe read from the semantics tree. */
@Composable
public actual fun Modifier.automationId(id: String): Modifier = automationTestTag(id)
