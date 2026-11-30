package com.mowtiie.writa

import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString

/** The text of [resource] as the app shows it, so a test can find it on screen. */
fun text(
    resource: StringResource,
    vararg args: Any,
): String = runBlocking { getString(resource, *args) }

/** The text of [resource] for [count]. Its argument is [count] itself unless [args] are given. */
fun text(
    resource: PluralStringResource,
    count: Int,
    vararg args: Any,
): String = runBlocking { getPluralString(resource, count, *(if (args.isEmpty()) arrayOf(count) else args)) }
