@file:OptIn(ExperimentalSerializationApi::class)

package com.mowtiie.writa.feature.settings.backup

import kotlinx.io.Buffer
import kotlinx.io.IOException
import kotlinx.io.RawSink
import kotlinx.io.Sink
import kotlinx.io.Source
import kotlinx.io.buffered
import kotlinx.io.readCodePointValue
import kotlinx.io.writeString
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.encoding.CompositeDecoder
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.decodeStructure
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.io.decodeFromSource
import kotlinx.serialization.json.io.encodeToSink
import kotlin.time.Instant

/** Reads and writes the backup file as a stream. The caller owns, and closes, what the source and sink wrap. */
interface BackupCodec {
    /** Writes the file to [sink] and flushes it, leaving it open. */
    @Throws(IOException::class)
    fun write(
        sink: Sink,
        notes: List<BackupNote>,
        exportedAt: Instant,
    )

    /** @throws InvalidBackupException @throws UnsupportedBackupVersionException @throws IOException */
    @Throws(IOException::class)
    fun read(source: Source): List<BackupNote>
}

/**
 * The JSON backup file:
 * `{"version":1,"exportedAt":<epoch ms>,"notes":[{"title","content","createdAt"?,"updatedAt"?,"pinned"?,"archived"?,"tags"?}]}`.
 * Both directions stream, so a large backup never exists as one string. The reader accepts the keys in any order
 * (`version` may follow `notes`), ignores what it does not know, and drops values of the wrong type. The file is
 * plain text: it is not encrypted.
 *
 * Files are written byte for byte as the 1.x and 2.0 apps wrote them with Android's `JsonWriter`: two-space indent,
 * `false`, empty and missing values left out, and U+2028 / U+2029 escaped.
 */
class BackupFormat : BackupCodec {
    override fun write(
        sink: Sink,
        notes: List<BackupNote>,
        exportedAt: Instant,
    ) {
        val file =
            BackupFile(
                version = BackupRules.VERSION,
                exportedAt = exportedAt.toEpochMilliseconds(),
                notes =
                    notes.map {
                        BackupFileNote(
                            it.title,
                            it.content,
                            it.createdAt,
                            it.pinned,
                            it.archived,
                            it.tags,
                            it.updatedAt,
                            it.notebook,
                        )
                    },
            )
        val escaped = LineSeparatorEscapingSink(sink).buffered()
        writer.encodeToSink(BackupFile.serializer(), file, escaped)
        escaped.flush()
        sink.flush()
    }

    override fun read(source: Source): List<BackupNote> {
        requireObjectAhead(source)
        val raw =
            try {
                reader.decodeFromSource(RawBackupReader, source)
            } catch (e: SerializationException) {
                throw InvalidBackupException(if (source.exhausted()) CUT_OFF else NOT_A_BACKUP, e)
            } catch (e: IllegalArgumentException) {
                throw InvalidBackupException(NOT_A_BACKUP, e)
            }
        return BackupRules.interpret(raw)
    }

    /**
     * A backup is a JSON object. Checking the first character here, after any byte-order mark and spaces (which
     * Windows editors add), turns a foreign document like `null` or `42` into [InvalidBackupException].
     */
    private fun requireObjectAhead(source: Source) {
        while (true) {
            if (source.exhausted()) throw InvalidBackupException(CUT_OFF)
            val next = source.peek().readCodePointValue()
            val blank = next == BYTE_ORDER_MARK || (next <= Char.MAX_VALUE.code && next.toChar().isWhitespace())
            if (!blank) break
            source.skip(utf8Length(next))
        }
        if (source.peek().readByte() != OBJECT_START) throw InvalidBackupException(NOT_A_BACKUP)
    }

    private fun utf8Length(codePoint: Int): Long =
        when {
            codePoint < 0x80 -> 1
            codePoint < 0x800 -> 2
            codePoint < 0x10000 -> 3
            else -> 4
        }

    private companion object {
        const val BYTE_ORDER_MARK = 0xFEFF
        const val OBJECT_START = '{'.code.toByte()
        const val NOT_A_BACKUP = "Not a backup file"
        const val CUT_OFF = "The backup file is cut off"

        val writer =
            Json {
                prettyPrint = true
                prettyPrintIndent = "  "
                encodeDefaults = false
                explicitNulls = false
            }

        val reader = Json { ignoreUnknownKeys = true }
    }
}

/** The file as written. Defaults are left out of the file, so only what is set appears. */
@Serializable
private class BackupFile(
    val version: Int,
    val exportedAt: Long,
    val notes: List<BackupFileNote>,
)

@Serializable
private class BackupFileNote(
    val title: String,
    val content: String,
    val createdAt: String? = null,
    val pinned: Boolean = false,
    val archived: Boolean = false,
    val tags: List<String> = emptyList(),
    val updatedAt: String? = null,
    /** After the others, so the files of notes in no notebook are what older versions wrote. */
    val notebook: List<String> = emptyList(),
)

/**
 * Reads the top-level object key by key, so `notes` may come before `version`, and several `notes` arrays add up.
 * Each value is read as a tree and checked for its type here, which is how values of the wrong type are dropped.
 */
private object RawBackupReader : DeserializationStrategy<RawBackup> {
    private const val VERSION = 0
    private const val NOTES = 1

    override val descriptor: SerialDescriptor =
        buildClassSerialDescriptor("WritaBackup") {
            element("version", JsonElement.serializer().descriptor, isOptional = true)
            element("notes", JsonElement.serializer().descriptor, isOptional = true)
        }

    override fun deserialize(decoder: Decoder): RawBackup =
        decoder.decodeStructure(descriptor) {
            var version: Int? = null
            var notes: List<RawBackupNote>? = null
            while (true) {
                when (val index = decodeElementIndex(descriptor)) {
                    VERSION -> {
                        version =
                            versionOf(decodeSerializableElement(descriptor, index, JsonElement.serializer()))
                    }

                    NOTES -> {
                        val value = decodeSerializableElement(descriptor, index, JsonElement.serializer())
                        if (value is JsonArray) {
                            notes =
                                notes.orEmpty() + value.filterIsInstance<JsonObject>().map(::noteOf)
                        }
                    }

                    CompositeDecoder.DECODE_DONE -> {
                        break
                    }

                    else -> {
                        throw SerializationException("Unexpected key index $index")
                    }
                }
            }
            RawBackup(version, notes)
        }

    /** A whole number, written as a number or as text; anything else makes the file invalid. */
    private fun versionOf(value: JsonElement): Int {
        val content = (value as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content
        val number =
            content?.toIntOrNull() ?: content?.toDoubleOrNull()?.takeIf { it == it.toInt().toDouble() }?.toInt()
        return number ?: throw SerializationException("The version is not a whole number")
    }

    private fun noteOf(entry: JsonObject): RawBackupNote =
        RawBackupNote(
            title = entry.text("title"),
            content = entry.text("content"),
            createdAt = entry.text("createdAt"),
            updatedAt = entry.text("updatedAt"),
            pinned = entry.flag("pinned"),
            archived = entry.flag("archived"),
            tags =
                (entry["tags"] as? JsonArray)?.mapNotNull {
                    (it as? JsonPrimitive)
                        ?.takeIf(
                            JsonPrimitive::isString,
                        )?.content
                },
            notebook =
                (entry["notebook"] as? JsonArray)?.mapNotNull {
                    (it as? JsonPrimitive)?.takeIf(JsonPrimitive::isString)?.content
                },
        )

    private fun JsonObject.text(key: String): String? = (get(key) as? JsonPrimitive)?.takeIf { it.isString }?.content

    private fun JsonObject.flag(key: String): Boolean? =
        (get(key) as? JsonPrimitive)?.takeIf { !it.isString }?.content?.let {
            when (it) {
                "true" -> true
                "false" -> false
                else -> null
            }
        }
}

/**
 * Escapes U+2028 and U+2029 as `\u2028` and `\u2029` on their way to [out], as Android's `JsonWriter` did. In the
 * JSON written here they only occur inside strings, so the escape is always valid. Their UTF-8 forms are
 * E2 80 A8 and E2 80 A9, which may be split across writes. Closing leaves [out] open: the caller owns it.
 */
private class LineSeparatorEscapingSink(
    private val out: Sink,
) : RawSink {
    /** How many bytes of E2 80 have been held back so far. */
    private var held = 0

    override fun write(
        source: Buffer,
        byteCount: Long,
    ) {
        repeat(byteCount.toInt()) { accept(source.readByte()) }
    }

    private fun accept(byte: Byte) {
        when {
            held == 0 && byte == LEAD -> {
                held = 1
            }

            held == 1 && byte == MIDDLE -> {
                held = 2
            }

            held == 2 && byte == LINE -> {
                escape("\\u2028")
            }

            held == 2 && byte == PARAGRAPH -> {
                escape("\\u2029")
            }

            held == 0 -> {
                out.writeByte(byte)
            }

            else -> {
                release()
                accept(byte)
            }
        }
    }

    private fun escape(text: String) {
        out.writeString(text)
        held = 0
    }

    private fun release() {
        if (held >= 1) out.writeByte(LEAD)
        if (held >= 2) out.writeByte(MIDDLE)
        held = 0
    }

    override fun flush() = out.flush()

    override fun close() {
        release()
        out.flush()
    }

    private companion object {
        const val LEAD = 0xE2.toByte()
        const val MIDDLE = 0x80.toByte()
        const val LINE = 0xA8.toByte()
        const val PARAGRAPH = 0xA9.toByte()
    }
}
