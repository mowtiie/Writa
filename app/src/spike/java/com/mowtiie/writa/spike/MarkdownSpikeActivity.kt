package com.mowtiie.writa.spike

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.core.ui.markdown.MarkdownText
import com.mowtiie.writa.core.ui.markdown.TaskLists
import com.mowtiie.writa.core.ui.theme.WritaTheme

/** Markdown spike: renders sample notes through MarkdownText in the minified build, with no login needed. */
class MarkdownSpikeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WritaTheme {
                Surface(Modifier.fillMaxSize()) {
                    var content by remember { mutableStateOf(SAMPLE) }
                    val opened = remember { mutableStateListOf<String>() }
                    val blocked = remember { mutableStateListOf<String>() }
                    // Stands in for the platform: records what would have been opened instead of starting a browser.
                    val recorder =
                        remember {
                            object : UriHandler {
                                override fun openUri(uri: String) {
                                    Log.w(TAG, "opened $uri")
                                    opened += uri
                                }
                            }
                        }
                    var lazy by remember { mutableStateOf(false) }
                    Column(Modifier.safeDrawingPadding().padding(16.dp)) {
                        FlowRow {
                            OutlinedButton(onClick = { content = SAMPLE }) { Text("Sample") }
                            OutlinedButton(onClick = { content = quotes(200) }) { Text("Quotes 200") }
                            OutlinedButton(onClick = { content = quotes(2_000) }) { Text("Quotes 2000") }
                            OutlinedButton(onClick = { content = lists(300) }) { Text("Lists 300") }
                            for (kb in listOf(50, 150, 300, 500, 2_000)) {
                                OutlinedButton(onClick = { content = big(kb) }) { Text("$kb KB") }
                            }
                            OutlinedButton(onClick = { lazy = !lazy }) { Text(if (lazy) "Lazy: on" else "Lazy: off") }
                        }
                        Text(
                            "opened=${opened.toList()} blocked=${blocked.toList()}",
                            style = MaterialTheme.typography.labelSmall,
                        )
                        val markdown: @Composable (Modifier) -> Unit = { modifier ->
                            CompositionLocalProvider(LocalUriHandler provides recorder) {
                                MarkdownText(
                                    content = content,
                                    onTaskToggle = { offset ->
                                        TaskLists.toggle(content, offset)?.let { content = it }
                                    },
                                    onLinkBlocked = {
                                        Log.w(TAG, "blocked $it")
                                        blocked += it
                                    },
                                    lazy = lazy,
                                    modifier = modifier,
                                )
                            }
                        }
                        Box(Modifier.weight(1f)) {
                            if (lazy) {
                                markdown(Modifier.fillMaxSize())
                            } else {
                                Column(Modifier.verticalScroll(rememberScrollState())) { markdown(Modifier) }
                            }
                        }
                    }
                }
            }
        }
    }

    private companion object {
        const val TAG = "MarkdownSpike"

        val SAMPLE =
            """
            # Heading one
            ## Heading two
            Some **bold**, *italic*, `code` and ~~strike~~.

            [good](https://example.com) · [evil](javascript:alert(1)) · [local](file:///sdcard/x) · <https://auto.example.com> · [swap][ref]

            ![a cat](https://example.com/cat.png)

            Inline ![dog](file:///sdcard/dog.png) image.

            Raw <b>html</b> and <script>alert(1)</script>

            - [ ] first
              - [X] nested upper
            * [x] star

            > quote
            """.trimIndent() + "\n\n[ref]: intent://evil#Intent;end\n"

        fun quotes(depth: Int) = ">".repeat(depth) + " deep\n"

        fun lists(depth: Int) = (0 until depth).joinToString("") { "  ".repeat(it) + "- item $it\n" }

        const val PARAGRAPH = "Lorem ipsum **dolor** sit _amet_ [link](https://example.com).\n\n"

        fun big(kb: Int) = PARAGRAPH.repeat(kb * 1024 / PARAGRAPH.length)
    }
}
