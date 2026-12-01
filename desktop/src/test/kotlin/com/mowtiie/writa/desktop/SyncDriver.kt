package com.mowtiie.writa.desktop

import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.feature.notes.RefreshState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.system.exitProcess

/**
 * The desktop side of the two-device sync test: one command per run, on the real [DesktopContainer] (its cache, sync
 * engine and DPAPI storage) over a data folder that lasts between runs, so a test can take turns with the phone.
 *
 * `./gradlew :desktop:syncDriver -Pargs="<data dir>|<command>|<arg>|…"`, with the server from local.properties in
 * WRITA_URL and WRITA_KEY. WRITA_OFFLINE=1 sends every request to a dead proxy, so changes stay queued as they
 * would on a computer with no network. Commands:
 * - `connect`, `signup <email> <password>`, `signin <email> <password>`
 * - `create <title> <content> [tags,comma,separated]`, `edit <title> <content>`, `trash <title>`,
 *   `renametag <from> <to>`, `deletetag <tag>`
 * - `sync` (upload, then download), `list` (sync first unless offline, then every note and the queue)
 */
fun main(args: Array<String>) {
    val parts = args.joinToString(" ").split('|')
    require(parts.size >= 2) { "usage: <data dir>|<command>|<args…>" }
    val offline = System.getenv("WRITA_OFFLINE") == "1"
    if (offline) {
        for (scheme in listOf("http", "https")) {
            System.setProperty("$scheme.proxyHost", "127.0.0.1")
            System.setProperty("$scheme.proxyPort", "9")
        }
    }
    val container = DesktopContainer(File(parts[0]).apply { mkdirs() })
    val command = parts[1]
    val arg = parts.drop(2)
    val code =
        try {
            runBlocking { run(container, command, arg, offline) }
            0
        } catch (e: Exception) {
            println("ERROR ${e::class.simpleName}: ${e.message}")
            1
        } finally {
            container.close()
        }
    exitProcess(code)
}

private suspend fun run(
    c: DesktopContainer,
    command: String,
    arg: List<String>,
    offline: Boolean,
) {
    val notes = c.noteRepository

    suspend fun find(title: String): Note =
        (notes.observeActive().first() + notes.observeArchived().first()).firstOrNull { it.title == title }
            ?: error("no note titled \"$title\"")

    suspend fun settle() {
        if (offline) {
            // The upload a change starts fails against the dead proxy; give it a moment so it is over.
            delay(1_500)
            return
        }
        notes.refresh()
        val state = notes.refreshState.value
        if (state is RefreshState.Failed) error("sync failed: $state")
    }
    when (command) {
        "connect" -> {
            c.connectionStore.save(
                System.getenv("WRITA_URL") ?: error("WRITA_URL"),
                System.getenv("WRITA_KEY") ?: error("WRITA_KEY"),
            )
            println("connected")
        }

        "signup" -> {
            println("signup: ${c.authRepository.signUp(arg[0], arg[1])}")
            settle()
        }

        "signin" -> {
            c.authRepository.signIn(arg[0], arg[1])
            println("signed in")
            settle()
        }

        "create" -> {
            val tags = arg.getOrNull(2)?.split(',')?.filter { it.isNotBlank() } ?: emptyList()
            notes.create(arg[0], arg[1], tags, pinned = false)
            println("created \"${arg[0]}\"")
            settle()
        }

        "edit" -> {
            notes.save(find(arg[0]).copy(content = arg[1]))
            println("edited \"${arg[0]}\"")
            settle()
        }

        "trash" -> {
            notes.moveToTrash(find(arg[0]).id)
            println("trashed \"${arg[0]}\"")
            settle()
        }

        "renametag" -> {
            println("renamed tag on ${notes.renameTag(arg[0], arg[1])} notes")
            settle()
        }

        "deletetag" -> {
            println("deleted tag on ${notes.deleteTag(arg[0])} notes")
            settle()
        }

        "sync" -> {
            settle()
            println("synced")
        }

        "list" -> {
            if (!offline) settle()

            fun show(
                label: String,
                list: List<Note>,
            ) = list.sortedBy { it.title }.forEach { n ->
                val content = n.content.orEmpty().replace("\n", "\\n")
                println("$label | ${n.title} | $content | tags=${n.tags.joinToString(",")} | ${n.syncState}")
            }
            show("active", notes.observeActive().first())
            show("archived", notes.observeArchived().first())
            show("trashed", notes.observeTrashed().first())
            println("pending=${notes.observePendingCount().first()}")
        }

        else -> {
            error("unknown command $command")
        }
    }
}
