package com.mowtiie.writa.feature.settings.backup

/**
 * Backup files exactly as the Android app 2.0 wrote them with `android.util.JsonWriter`, captured on the Lite_Plus
 * emulator on 2026-11-30 from [GoldenFiles.notes] with an export time of [GoldenFiles.EXPORTED_AT]. New code must
 * read them and write the same bytes.
 */
object GoldenFiles {
    const val EXPORTED_AT = "2026-11-05T12:30:09Z"

    const val EMPTY =
        "{\n" +
            "  \"version\": 1,\n" +
            "  \"exportedAt\": 1793881809000,\n" +
            "  \"notes\": []\n" +
            "}"

    const val FULL =
        "{\n" +
            "  \"version\": 1,\n" +
            "  \"exportedAt\": 1793881809000,\n" +
            "  \"notes\": [\n" +
            "    {\n" +
            "      \"title\": \"First\",\n" +
            "      \"content\": \"line one\\nline two\",\n" +
            "      \"createdAt\": \"2026-01-01T00:00:00Z\"\n" +
            "    },\n" +
            "    {\n" +
            "      \"title\": \"Unicode é中文 😀\",\n" +
            "      \"content\": \"quote \\\" backslash \\\\ tab \\t slash /\"\n" +
            "    },\n" +
            "    {\n" +
            "      \"title\": \"Empty content\",\n" +
            "      \"content\": \"\",\n" +
            "      \"createdAt\": \"2026-11-01T10:00:00.123456+00:00\"\n" +
            "    },\n" +
            "    {\n" +
            "      \"title\": \"Flags\",\n" +
            "      \"content\": \"x\",\n" +
            "      \"pinned\": true,\n" +
            "      \"archived\": true,\n" +
            "      \"tags\": [\n" +
            "        \"Work\",\n" +
            "        \"Home Office\"\n" +
            "      ]\n" +
            "    },\n" +
            "    {\n" +
            "      \"title\": \"Pinned only\",\n" +
            "      \"content\": \"p\",\n" +
            "      \"pinned\": true\n" +
            "    },\n" +
            "    {\n" +
            "      \"title\": \"Archived only\",\n" +
            "      \"content\": \"a\",\n" +
            "      \"archived\": true,\n" +
            "      \"tags\": [\n" +
            "        \"solo\"\n" +
            "      ]\n" +
            "    },\n" +
            "    {\n" +
            "      \"title\": \"Control\",\n" +
            "      \"content\": \"bell \\u0007 nul \\u0000 unit \\u001f del \u007F cr \\r ff \\f bs \\b\"\n" +
            "    },\n" +
            "    {\n" +
            "      \"title\": \"Separators\",\n" +
            "      \"content\": \"line\\u2028para\\u2029end\"\n" +
            "    },\n" +
            "    {\n" +
            "      \"title\": \"Html\",\n" +
            "      \"content\": \"<b>a & b = 'c'</b> </script>\"\n" +
            "    },\n" +
            "    {\n" +
            "      \"title\": \"Markdown\",\n" +
            "      \"content\": \"# Plan\\n\\n- [ ] milk  \\n    * [X] eggs\\n1) one\\n\\n" +
            "> quote with `code` and **bold**\\n\\n```kotlin\\nval x = \\\"y\\\" \\\\ z\\n```\\n\\n" +
            "| a | b |\\n|---|---|\\n[link](https://example.com \\\"t\\\") <b>html</b> \\\\*esc\\\\*\",\n" +
            "      \"tags\": [\n" +
            "        \"md\"\n" +
            "      ]\n" +
            "    }\n" +
            "  ]\n" +
            "}"

    const val MARKDOWN =
        "# Plan\n\n- [ ] milk  \n    * [X] eggs\n1) one\n\n> quote with `code` and **bold**\n\n" +
            "```kotlin\nval x = \"y\" \\ z\n```\n\n" +
            "| a | b |\n|---|---|\n[link](https://example.com \"t\") <b>html</b> \\*esc\\*"

    /** The notes [FULL] was written from. */
    val notes =
        listOf(
            BackupNote("First", "line one\nline two", "2026-01-01T00:00:00Z", emptyList(), false, false),
            BackupNote("Unicode é中文 😀", "quote \" backslash \\ tab \t slash /", null, emptyList(), false, false),
            BackupNote("Empty content", "", "2026-11-01T10:00:00.123456+00:00", emptyList(), false, false),
            BackupNote("Flags", "x", null, listOf("Work", "Home Office"), true, true),
            BackupNote("Pinned only", "p", null, emptyList(), true, false),
            BackupNote("Archived only", "a", null, listOf("solo"), false, true),
            BackupNote(
                "Control",
                "bell \u0007 nul \u0000 unit \u001F del \u007F cr \r ff \u000C bs \b",
                null,
                emptyList(),
                false,
                false,
            ),
            BackupNote("Separators", "line para end", null, emptyList(), false, false),
            BackupNote("Html", "<b>a & b = 'c'</b> </script>", null, emptyList(), false, false),
            BackupNote("Markdown", MARKDOWN, null, listOf("md"), false, false),
        )
}
